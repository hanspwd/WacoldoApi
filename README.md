<p align="center">
  <h1 align="center">Wacoldo API</h1>
  <p align="center">Backend de <strong>WacoldoWeb</strong> · API Gateway + Autenticación + Usuarios</p>
  <br>
  <p align="center">
    <img src="https://img.shields.io/badge/Spring_Boot-4.0.7-6DB33F?logo=springboot" alt="Spring Boot">
    <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk" alt="Java">
    <img src="https://img.shields.io/badge/Spring_Cloud-2025.1.2-6DB33F" alt="Spring Cloud">
    <img src="https://img.shields.io/badge/PostgreSQL-15-4169E1?logo=postgresql" alt="PostgreSQL">
    <img src="https://img.shields.io/badge/JWT-JJWT_0.13.0-000000?logo=jsonwebtokens" alt="JWT">
    <img src="https://img.shields.io/badge/7_servicios-verde-brightgreen" alt="7 servicios">
  </p>
</p>

## Alcance actual

Este repositorio implementa el **núcleo de identidad** y el **núcleo transaccional** de **WacoldoWeb**:

- **`api-gateway`** — punto único de entrada (RBAC, validación JWT, HMAC interno, rate limiting, resiliencia, TLS).
- **`iniciosesion-service`** — autenticación (login), emisión/validación de JWT y **revocación**.
- **`registro-usuarios-service`** — registro de usuarios, perfiles, roles y **anti-IDOR** de direcciones.
- **`catalogo-inventario-service`** — catálogo público de productos e inventario (stock).
- **`pedidos-service`** — pedidos desde el carrito; recalcula precio/stock contra el catálogo y descuenta inventario.
- **`contacto-service`** — mensajes/tickets del formulario público de contacto.
- **`pagos-service`** — pasarela de pago (capa anti-corrupción sobre un PSP) y **Saga del checkout** (compensación de stock si el pago se rechaza).

> El carrito vive en el cliente (WacoldoWeb) en esta fase. El **soporte avanzado** (reseñas, notificaciones, chat) se incorporará en próximas iteraciones.

## Stack

| Categoría | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.0.7 |
| Gateway | Spring Cloud Gateway 2025.1.2 (`spring-cloud-starter-gateway-server-webflux`) |
| Seguridad | Spring Security 7 · JJWT 0.13.0 (HMAC-SHA) |
| Persistencia | Spring Data JPA / Hibernate · PostgreSQL 15 (`postgres:15-alpine`) |
| Resiliencia | Resilience4j (Circuit Breaker + timeouts) |
| Documentación | SpringDoc OpenAPI (botón *Authorize* Bearer) |
| Build | Apache Maven |

## Servicios

| Servicio | Puerto | Base REST | Propósito |
|---|---|---|---|
| `api-gateway` | `18080` | `/api/v1/**` | Enrutamiento, RBAC, validación JWT, HMAC interno, rate limit, circuit breaker, CORS, TLS |
| `iniciosesion-service` | `18086` | `/api/v1/auth` | Login/logout, JWT (emisión/validación), revocación por `jti`, recuperación de contraseña |
| `registro-usuarios-service` | `18081` | `/api/v1/usuarios` | Registro, perfiles, roles, direcciones y anti-IDOR |
| `catalogo-inventario-service` | `18087` | `/api/v1/productos` | Catálogo público, inventario/stock y descuento de stock |
| `pedidos-service` | `18089` | `/api/v1/pedidos` | Pedidos desde el carrito; valida precio/stock y descuenta inventario |
| `contacto-service` | `18088` | `/api/v1/contacto` | Mensajes/tickets del formulario público de contacto |
| `pagos-service` | `18085` | `/api/v1/pagos` | Intención de pago (PSP) + webhook y Saga de checkout |

Paquetes Java profesionales por dominio: **`com.wacoldo.gateway`**, **`com.wacoldo.auth`**, **`com.wacoldo.usuarios`** (groupId Maven `com.wacoldo`).

## Arquitectura

```
        WacoldoWeb (React)
              │  HTTPS/HTTP + Authorization: Bearer <JWT>
              ▼
       ┌──────────────────────────────────────────────┐
       │              api-gateway :8080                 │
       │  RBAC + JWT + HMAC interno + rate limit + CB   │
       └───────┬───────────────────────────┬───────────┘
               │ /api/v1/auth/**           │ /api/v1/usuarios/**
               ▼                           ▼
     iniciosesion-service :8086 ─────► registro-usuarios-service :8081
             (JWT / revocación)      (comunicación interna firmada con HMAC)
               │                           │
               ▼                           ▼
        PostgreSQL 15 (iniciosesion_db)   PostgreSQL 15 (usuarios_db)
```

- **Punto único de entrada**: `api-gateway` rutea por dominio y aplica seguridad centralizada.
- **Sin service discovery ni config server**: URLs fijas configurables por entorno (aceptable para este alcance).
- **Base de datos por servicio** (schema-per-service) en PostgreSQL 15.

## Seguridad

### API Gateway (Spring Cloud Gateway)
- **Validación JWT** (HS256) local + **consulta de revocación** a iniciosesion con caché.
- **RBAC** por método + ruta.
- **HMAC interno**: firma `X-Internal-Signature` que los servicios verifican (bloquea acceso directo / bypass).
- **Anti-spoofing** de cabeceras `X-User-*` y `X-Internal-*`.
- **Rate limiting** en `POST /api/v1/auth/login`.
- **Resiliencia**: timeouts (`connect-timeout`/`response-timeout`) + **Circuit Breaker** (Resilience4j) con fallback `503`.
- **CORS** configurable y **TLS** de borde opcional.

### iniciosesion-service
- **JJWT 0.13.0**, **stateless** (el token no se guarda), claims `sub`, `roles`, `iat`, `exp` (+ `jti`/`iss`/`usuarioId`).
- **Revocación**: `POST /api/v1/auth/logout` guarda el `jti` en `token_revocado`; `/validar` y el gateway lo rechazan.
- `SecurityConfig` **STATELESS**, CSRF off, **`PasswordEncoder` (BCrypt)**, `@EnableMethodSecurity`; Swagger con botón **Authorize**.

### registro-usuarios-service
- Autorregistro con **`ROLE_CLIENTE`** por defecto y seed de roles/perfiles.
- **Anti-IDOR**: un usuario solo accede a sus propias direcciones (o es administrador).
- Comunicación **interna firmada con HMAC** hacia `iniciosesion` al crear credenciales.

### Matriz RBAC (gateway)

| Recurso | Público | Autenticado | Roles |
|---|---|---|---|
| `POST /api/v1/auth/login` · `/logout` · `/recuperar` · `/restablecer` | ✅ | | |
| `POST /api/v1/usuarios/registro` | ✅ | | |
| `/api/v1/auth/**` (resto) | | ✅ | |
| `/api/v1/usuarios/direcciones/**` | | ✅ | |
| `/api/v1/usuarios/**` (gestión de personal/roles) | | | `ROLE_SUPER_ADMIN` |

### Documentación interactiva (Swagger / OpenAPI)

- **URL:** `http://localhost:8086/doc/swagger-ui.html` (auth) y
  `http://localhost:8081/doc/swagger-ui.html` (usuarios); ambos redirigen a
  `…/doc/swagger-ui/index.html`.
- **Contrato JSON:** `…/v3/api-docs`.
- **Autorización:** botón **Authorize** → `Bearer <JWT>`.
- Las rutas `/doc`, `/swagger-ui`, `/v3/api-docs` y `/webjars` están **exentas de la firma HMAC**
  (`InternalRequestGuard`) porque no exponen datos de negocio; el resto de `/api/**` la exige.
  En producción se recomienda **deshabilitar springdoc** (`springdoc.api-docs.enabled=false`).

### Revocación de tokens

- `POST /api/v1/auth/logout` registra el `jti` en `token_revocado` (idempotente).
- El gateway consulta la revocación con **caché** (`security.revocation.cache-ttl-ms`, 30 s por
  defecto), por lo que un token recién revocado puede seguir aceptándose **hasta 30 s**; después
  devuelve `401`.

### Secretos (estándar de industria)
- Sin secretos en el código; **`SecretsGuard` fail-fast** (≥32 bytes).
- Modo estricto `APP_SECURITY_STRICT_SECRETS=true` rechaza los valores de ejemplo (producción).
- Recomendado: **HashiCorp Vault** / AWS-GCP-Azure Secret Manager.

## Seed de datos (alineado con WacoldoWeb)

| Correo | Contraseña | Rol |
|---|---|---|
| `superadmin@duoc.cl` | `super123` | `ROLE_SUPER_ADMIN` |
| `admin@duoc.cl` | `admin123` | `ROLE_ADMIN` |
| `vendedor@duoc.cl` | `vende123` | `ROLE_VENDEDOR` |

Los **clientes** se autorregistran desde `/registro` de la tienda.

## Variables de entorno

| Variable | Servicio(s) | Descripción |
|---|---|---|
| `JWT_SECRET` | gateway, iniciosesion | Secreto HS256 (≥32 bytes) |
| `JWT_EXPIRATION_MS` | iniciosesion | Expiración del token (default `86400000`) |
| `INTERNAL_HMAC_SECRET` | gateway, iniciosesion, registro | Secreto de firma interna |
| `APP_SECURITY_STRICT_SECRETS` | gateway, iniciosesion, registro | `true` en producción |
| `CORS_ALLOWED_ORIGINS` | gateway | Orígenes permitidos (CSV) |

## Base de datos (PostgreSQL 15 · Alpine)

```bash
docker compose up -d postgres
```

- `docker/postgres/initdb/01-databases.sql` crea `usuarios_db`, `iniciosesion_db`, `productos_db`, `pedidos_db` y `contacto_db`.
- Cada servicio apunta a `jdbc:postgresql://127.0.0.1:5432/<db>` y crea sus tablas con `ddl-auto=update`.

## Cómo ejecutar

Requisitos: **JDK 21** y **Docker**. No necesitas Maven instalado: el repositorio incluye el **Maven Wrapper** (`./mvnw`, Maven 3.9.15).

```bash
# 1) PostgreSQL
docker compose up -d postgres

# 2) Secretos (dev) — mismos valores en gateway y servicios
export JWT_SECRET="cambia-esto-por-un-secreto-de-al-menos-32-bytes"
export INTERNAL_HMAC_SECRET="cambia-esto-por-un-secreto-interno-de-al-menos-32-bytes"

# 3) Servicios de negocio (ejecutan su seed al iniciar). Usa el wrapper ./mvnw
./mvnw -pl iniciosesion-service        spring-boot:run   # :18086
./mvnw -pl registro-usuarios-service   spring-boot:run   # :18081
./mvnw -pl catalogo-inventario-service spring-boot:run   # :18087
./mvnw -pl pedidos-service             spring-boot:run   # :18089
./mvnw -pl contacto-service            spring-boot:run   # :18088
./mvnw -pl pagos-service               spring-boot:run   # :18085

# 4) API Gateway (punto único de entrada)
./mvnw -pl api-gateway                 spring-boot:run   # :18080
```

El frontend **WacoldoWeb** consume `http://localhost:18080/api/v1`
(`VITE_ENABLE_MICROSERVICES=true` y `VITE_API_GATEWAY_URL=http://localhost:18080/api/v1`).

### Stack completo con Docker

```bash
docker compose -f docker-compose.services.yml up --build
```

### TLS en el gateway (opcional)

```bash
bash scripts/gen-tls.sh
GATEWAY_TLS_ENABLED=true ./mvnw -pl api-gateway spring-boot:run
curl -k https://localhost:18080/actuator/health
```

## Pruebas

- `./mvnw test` sobre el reactor de **7 módulos** (suite completa en verde).
- **Cobertura (gate JaCoCo)**: `catalogo-inventario`, `pedidos`, `contacto` y `pagos` aplican un gate **BUNDLE ≥70% líneas / ≥50% ramas** en la fase `test`, excluyendo infraestructura (`config`, `security`, `dto`, `model`, `exception`, `client`).
- **E2E**: `scripts/e2e-test.sh` valida login, RBAC, HMAC anti-bypass, registro, **anti-IDOR**, **revocación**, el **flujo de compra y la Saga de pago** (catálogo → pedido → intención de pago → webhook aprobado/rechazado) y el **bloqueo de endpoints internos** sin `X-Internal-Only` (requiere PostgreSQL + los servicios arriba).

## CI/CD (`.github/workflows/ci.yml`)

1. **build-test** — `./mvnw test` del reactor (7 módulos) sobre **JDK 21**.
2. **e2e** — levanta PostgreSQL 15, arranca auth + registro + gateway y ejecuta `scripts/e2e-test.sh`.
3. **docker** — construye la imagen de cada servicio (`api-gateway`, `iniciosesion-service`, `registro-usuarios-service`, `catalogo-inventario-service`, `pedidos-service`, `contacto-service`, `pagos-service`).

## Pendientes antes de producción

1. **Secret manager gestionado** (Vault/AWS/GCP/Azure): el fail-fast ya está implementado.
2. **Migraciones** con Flyway/Liquibase (hoy `ddl-auto=update`).
3. **TLS gestionado + mTLS** interno.
4. **Cifrado en reposo / backups / retención** de PostgreSQL.
5. **Escaneo** de dependencias e imágenes (OWASP Dependency-Check / Trivy).

> El soporte avanzado (reseñas, notificaciones, chat) se incorporará en próximas iteraciones. El carrito se mantiene en el cliente.