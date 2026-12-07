#!/usr/bin/env bash
# E2E de autenticación/RBAC/HMAC/registro/revocación/IDOR contra el API Gateway.
# Requiere los servicios y PostgreSQL arriba y el seed ejecutado.
set -uo pipefail
GW="${GATEWAY_URL:-http://localhost:18080}"
INC="${INICIOSESION_URL:-http://localhost:18086}"
FAILS=0

pass() { echo "  PASS: $1"; }
fail() { echo "  FAIL: $1"; FAILS=$((FAILS + 1)); }
assert_code() { # nombre esperado obtenido
  if [ "$2" = "$3" ]; then pass "$1 ($3)"; else fail "$1 (esperado $2, obtenido $3)"; fi
}
json_get() { python3 -c "import sys,json;print(json.load(sys.stdin).get('$1',''))" 2>/dev/null || true; }

GW_LOGIN="$GW/api/v1/auth/login"
GW_LOGOUT="$GW/api/v1/auth/logout"

login_token() { # correo contrasena  -> imprime "TOKEN USUARIOID"
  local resp body
  resp=$(curl -s -w '\n%{http_code}' -X POST "$GW_LOGIN" -H 'Content-Type: application/json' \
    -d "{\"correo\":\"$1\",\"contrasena\":\"$2\"}")
  body=$(printf '%s' "$resp" | head -n -1)
  printf '%s\t%s' "$(printf '%s' "$body" | json_get token)" "$(printf '%s' "$body" | json_get usuarioId)"
}

echo "== E2E: Wacoldo auth/gateway =="

# 1) login superadmin
RESP=$(curl -s -w '\n%{http_code}' -X POST "$GW_LOGIN" -H 'Content-Type: application/json' \
  -d '{"correo":"superadmin@duoc.cl","contrasena":"super123"}')
CODE=$(printf '%s' "$RESP" | tail -n1)
BODY=$(printf '%s' "$RESP" | head -n -1)
assert_code "login superadmin" 200 "$CODE"
TOKEN=$(printf '%s' "$BODY" | json_get token)
[ -n "$TOKEN" ] && pass "token emitido" || fail "token no emitido"

# 2) endpoint protegido con token SUPER
assert_code "GET personal-y-clientes (SUPER)" 200 \
  "$(curl -s -o /tmp/e2e_pyc.json -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$GW/api/v1/usuarios/personal-y-clientes")"
if grep -qE 'contrasenaHash|"password"' /tmp/e2e_pyc.json 2>/dev/null; then fail "fuga de datos sensibles"; else pass "sin fugas"; fi

# 3) sin token
assert_code "GET personal-y-clientes (sin token)" 401 \
  "$(curl -s -o /dev/null -w '%{http_code}' "$GW/api/v1/usuarios/personal-y-clientes")"

# 4) vendedor -> 403
VT=$(login_token vendedor@duoc.cl vende123 | cut -f1)
assert_code "vendedor -> endpoint SUPER" 403 \
  "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $VT" "$GW/api/v1/usuarios/personal-y-clientes")"

# 5) HMAC anti-bypass
assert_code "acceso directo iniciosesion (sin HMAC)" 401 \
  "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$INC/api/v1/auth/login" -H 'Content-Type: application/json' -d '{"correo":"superadmin@duoc.cl","contrasena":"super123"}')"

# 6) registro + login cliente A
TS=$(date +%s)
PHONE_A="+569${TS}1"
PHONE_B="+569${TS}2"
EMAIL_A="cliente.a.$TS@test.cl"
assert_code "registro cliente A" 201 \
  "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$GW/api/v1/usuarios/registro" -H 'Content-Type: application/json' \
     -d "{\"nombre\":\"Cliente A\",\"correo\":\"$EMAIL_A\",\"telefono\":\"$PHONE_A\",\"contrasenaInicial\":\"cliente123\"}")"
LA=$(login_token "$EMAIL_A" cliente123)
TOKEN_A=$(echo "$LA" | cut -f1); ID_A=$(echo "$LA" | cut -f2)
assert_code "login cliente A" 200 "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$GW_LOGIN" -H 'Content-Type: application/json' -d "{\"correo\":\"$EMAIL_A\",\"contrasena\":\"cliente123\"}")"

# 7) IDOR: A accede a sus propias direcciones (200), B intenta las de A (403)
assert_code "cliente A GET sus direcciones" 200 \
  "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN_A" "$GW/api/v1/usuarios/direcciones/$ID_A")"
EMAIL_B="cliente.b.$TS@test.cl"
curl -s -o /dev/null -X POST "$GW/api/v1/usuarios/registro" -H 'Content-Type: application/json' \
  -d "{\"nombre\":\"Cliente B\",\"correo\":\"$EMAIL_B\",\"telefono\":\"$PHONE_B\",\"contrasenaInicial\":\"cliente123\"}"
TOKEN_B=$(login_token "$EMAIL_B" cliente123 | cut -f1)
assert_code "cliente B -> direcciones de A (IDOR)" 403 \
  "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN_B" "$GW/api/v1/usuarios/direcciones/$ID_A")"

# 8) revocación: token nuevo -> logout -> el mismo token es rechazado
TOKEN_R=$(login_token superadmin@duoc.cl super123 | cut -f1)
assert_code "logout (revoca jti)" 200 \
  "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$GW_LOGOUT" -H 'Content-Type: application/json' -d "{\"token\":\"$TOKEN_R\"}")"
assert_code "token revocado -> 401" 401 \
  "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN_R" "$GW/api/v1/usuarios/personal-y-clientes")"

# 9) Flujo de compra (catálogo -> pedido -> pago) + Saga del checkout
PROD_CODE=$(curl -s "$GW/api/v1/productos" \
  | python3 -c "import sys,json;d=json.load(sys.stdin);print(d[0]['codigo'] if isinstance(d,list) and d else '')" 2>/dev/null || true)
if [ -n "$PROD_CODE" ]; then pass "catálogo público ($PROD_CODE)"; else fail "catálogo público vacío"; fi

# 9a) crear pedido (cliente A autenticado)
ORDER_RESP=$(curl -s -w '\n%{http_code}' -X POST "$GW/api/v1/pedidos/cliente" \
  -H "Authorization: Bearer $TOKEN_A" -H 'Content-Type: application/json' \
  -d "{\"items\":[{\"codigo\":\"$PROD_CODE\",\"cantidad\":1}],\"cupon\":\"DUOC10\",\"clienteCorreo\":\"$EMAIL_A\"}")
assert_code "crear pedido (cliente A)" 201 "$(printf '%s' "$ORDER_RESP" | tail -n1)"
PEDIDO_ID=$(printf '%s' "$ORDER_RESP" | head -n -1 | json_get id)

# 9b) endpoint interno (confirmar) sin cabecera interna vía gateway -> 403
assert_code "confirmar pedido SIN X-Internal-Only (bloqueado)" 403 \
  "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$GW/api/v1/pedidos/$PEDIDO_ID/confirmar" -H "Authorization: Bearer $TOKEN_A")"

# 9c) intención de pago
PAY_RESP=$(curl -s -w '\n%{http_code}' -X POST "$GW/api/v1/pagos/intencion" \
  -H "Authorization: Bearer $TOKEN_A" -H 'Content-Type: application/json' \
  -d "{\"pedidoId\":\"$PEDIDO_ID\",\"metodoPago\":\"tarjeta\"}")
assert_code "crear intención de pago" 201 "$(printf '%s' "$PAY_RESP" | tail -n1)"
TX=$(printf '%s' "$PAY_RESP" | head -n -1 | json_get transaccionId)

# 9d) webhook aprobado -> pedido PAGADO (Saga: confirmación)
assert_code "webhook pago aprobado" 200 \
  "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$GW/api/v1/pagos/webhook" -H "Authorization: Bearer $TOKEN_A" \
     -H 'Content-Type: application/json' -d "{\"transaccionId\":\"$TX\",\"aprobado\":true}")"
assert_code "pedido queda PAGADO" "PAGADO" \
  "$(curl -s -H "Authorization: Bearer $TOKEN_A" "$GW/api/v1/pedidos/$PEDIDO_ID" | json_get estado)"

# 9e) segundo pedido + pago RECHAZADO -> pedido CANCELADA (Saga: compensación de stock)
O2=$(curl -s -X POST "$GW/api/v1/pedidos/cliente" -H "Authorization: Bearer $TOKEN_A" -H 'Content-Type: application/json' \
  -d "{\"items\":[{\"codigo\":\"$PROD_CODE\",\"cantidad\":1}]}" | json_get id)
TX2=$(curl -s -X POST "$GW/api/v1/pagos/intencion" -H "Authorization: Bearer $TOKEN_A" -H 'Content-Type: application/json' \
  -d "{\"pedidoId\":\"$O2\"}" | json_get transaccionId)
assert_code "webhook pago rechazado" 200 \
  "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$GW/api/v1/pagos/webhook" -H "Authorization: Bearer $TOKEN_A" \
     -H 'Content-Type: application/json' -d "{\"transaccionId\":\"$TX2\",\"aprobado\":false}")"
assert_code "pedido queda CANCELADA (Saga)" "CANCELADA" \
  "$(curl -s -H "Authorization: Bearer $TOKEN_A" "$GW/api/v1/pedidos/$O2" | json_get estado)"

echo "== RESULT: $FAILS fallo(s) =="
[ "$FAILS" -eq 0 ] || exit 1