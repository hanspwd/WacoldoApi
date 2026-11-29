#!/usr/bin/env bash
# Genera un keystore PKCS12 autofirmado para TLS de borde en el API Gateway.
# Uso: bash scripts/gen-tls.sh [ruta_salida]
set -euo pipefail

OUT_DIR="${1:-api-gateway/src/main/resources/tls}"
PASS="${GATEWAY_KEYSTORE_PASSWORD:-changeit}"
ALIAS="${GATEWAY_KEY_ALIAS:-wacoldo-gateway}"

mkdir -p "$OUT_DIR"

keytool -genkeypair \
  -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 365 \
  -storetype PKCS12 -keystore "$OUT_DIR/keystore.p12" -storepass "$PASS" \
  -dname "CN=localhost, OU=Wacoldo, O=Wacoldo, L=Santiago, ST=RM, C=CL" \
  -ext "SAN=dns:localhost,ip:127.0.0.1"

echo "Keystore generado en $OUT_DIR/keystore.p12 (alias=$ALIAS, storepass=$PASS)"
echo "Para activar HTTPS: export GATEWAY_TLS_ENABLED=true (y opcional GATEWAY_KEYSTORE_PASSWORD)"