# 📚 API Wacoldo — Guía de endpoints (vía API Gateway)

- **Base URL (público):** `http://localhost:18080/api/v1`
- **Swagger unificado:** `http://localhost:18080/doc/swagger-ui.html` → muestra los **6 microservicios**
  (selector arriba). El botón **“Try it out”** llama al **gateway** (no al servicio directo). Para rutas
  protegidas: botón **Authorize** → `Bearer <JWT>`.
- **Roles canónicos:** `ROLE_SUPER_ADMIN`, `ROLE_ADMIN`, `ROLE_VENDEDOR`, `ROLE_CLIENTE`.

> ⚠️ **Los puertos directos** (`:18081/:18085/:18086/:18087/:18088/:18089`) exigen **firma HMAC**
> (anti-bypass): solo sirven para `/actuator/health` y `/doc/swagger-ui.html`. **Las APIs se llaman por
> el gateway `:18080`** (aplica JWT + RBAC + rate-limit + HMAC + rutas).

## 🔐 Matriz de acceso (RBAC en el gateway)

| Tipo | Rutas |
|---|---|
| **Público** | `POST /auth/login` · `/auth/logout` · `/auth/recuperar` · `/auth/restablecer` · `POST /usuarios/registro` · `GET /productos/**` · `POST /contacto/mensajes` · `GET` (Swagger/health) |
| **Autenticado** (cualquier rol) | `/auth/**` (resto) · `/usuarios/direcciones/**` · `/carrito/**` · `/pedidos/**` · `/pagos/**` · `/contacto/**` (resto) |
| **STAFF** (Vendedor/Admin/Super) | `POST/PUT/PATCH/DELETE /productos/**` (escrituras de catálogo) |
| **ADMIN** (Admin/Super) | `/productos/admin/**` |
| **SUPER_ADMIN** | `/usuarios/**` (gestión de personal/roles) |
| **Interno** (solo servicios, no clientes) | `POST /pedidos/{id}/confirmar` · `POST /pedidos/{id}/cancelar` · `/productos/inventario/**` |

## 🧩 Auth — `/api/v1/auth` (iniciosesion :18086)
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/auth/login` | Público |
| POST | `/auth/logout` | Público |
| POST | `/auth/recuperar` · `/auth/restablecer` | Público |
| GET | `/auth/validate` · `/auth/usuarios` | Autenticado |

## 👤 Usuarios — `/api/v1/usuarios` (registro :18081)
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/usuarios/registro` | Público |
| GET | `/usuarios/personal-y-clientes` · `/usuarios` · `/usuarios/{id}` · `/usuarios/correo/{correo}` | SUPER_ADMIN |
| PUT | `/usuarios/{id}` · `/usuarios/por-correo/{correo}` | SUPER_ADMIN |
| DELETE | `/usuarios/{id}` | SUPER_ADMIN |
| GET/PUT | `/usuarios/direcciones/**` | Autenticado (propias, anti-IDOR) |

## 📦 Catálogo — `/api/v1/productos` (catalogo :18087)
| Método | Ruta | Acceso |
|---|---|---|
| GET | `/productos` · `/productos/{codigo}` | Público |
| POST | `/productos` | STAFF |
| PUT | `/productos/{codigo}` | STAFF |
| DELETE | `/productos/{codigo}` | STAFF |
| POST | `/productos/inventario/descontar-stock` · `/reponer-stock` | Interno (HMAC + X-Internal-Only) |

## 🧾 Pedidos — `/api/v1/pedidos` (pedidos :18089)
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/pedidos/cliente` · `/pedidos` | Autenticado |
| GET | `/pedidos/cliente` · `/pedidos` · `/pedidos/{id}` | Autenticado |
| POST | `/pedidos/{id}/confirmar` · `/pedidos/{id}/cancelar` | Interno (X-Internal-Only) |

## 💳 Pagos — `/api/v1/pagos` (pagos :18085)
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/pagos/intencion` | Autenticado |
| POST | `/pagos/webhook` | Autenticado (PSP simulado) |
| GET | `/pagos/{id}` · `/pagos/pedido/{pedidoId}` · `/pagos` | Autenticado |

## ✉️ Contacto — `/api/v1/contacto` (contacto :18088)
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/contacto/mensajes` | Público |
| GET | `/contacto/mensajes` · `/contacto/mensajes/{id}` | Autenticado |
| DELETE | `/contacto/mensajes/{id}` | Autenticado |

---

## 🧪 Ejemplos (curl por el gateway)

```bash
GW=http://localhost:18080/api/v1

# Login (público) -> token
TOKEN=$(curl -s -X POST $GW/auth/login -H 'Content-Type: application/json' \
  -d '{"correo":"superadmin@duoc.cl","contrasena":"super123"}' \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')

# Catálogo (público)
curl -s $GW/productos

# Registro cliente (público)
curl -s -X POST $GW/usuarios/registro -H 'Content-Type: application/json' \
  -d '{"nombre":"Ana","correo":"ana@test.cl","region":"Metropolitana","comuna":"Santiago","contrasenaInicial":"12345678"}'

# Usuarios (super-admin)
curl -s $GW/usuarios/personal-y-clientes -H "Authorization: Bearer $TOKEN"

# Pedido (cliente/autenticado) -> luego pago (Saga)
curl -s -X POST $GW/pedidos/cliente -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"items":[{"codigo":"PRD-001","cantidad":1}],"cupon":"DUOC10"}'

# Contacto (público)
curl -s -X POST $GW/contacto/mensajes -H 'Content-Type: application/json' \
  -d '{"nombre":"Ana","correo":"ana@test.cl","comentario":"Hola"}'
```

> **Cuentas seed:** `superadmin@duoc.cl/super123` · `admin@duoc.cl/admin123` · `vendedor@duoc.cl/vende123`.
> Los **clientes** se autorregistran con `POST /usuarios/registro`.