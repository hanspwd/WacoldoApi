<p align="center">
  <h1 align="center">Wacoldo API</h1>
  <p align="center">Backend de <strong>WacoldoWeb</strong> · API Gateway + Autenticación + Usuarios</p>
  <br>
  <p align="center">
    <img src="https://img.shields.io/badge/Spring_Boot-4.0.7-6DB33F?logo=springboot" alt="Spring Boot">
    <img src="https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk" alt="Java">
    <img src="https://img.shields.io/badge/Spring_Cloud-2025.1.2-6DB33F" alt="Spring Cloud">
    <img src="https://img.shields.io/badge/PostgreSQL-15-4169E1?logo=postgresql" alt="PostgreSQL">
    <img src="https://img.shields.io/badge/JWT-JJWT_0.13.0-000000?logo=jsonwebtokens" alt="JWT">
    <img src="https://img.shields.io/badge/3_servicios-verde-brightgreen" alt="3 servicios">
  </p>
</p>

## Alcance actual

Este repositorio implementa el **núcleo de identidad** de **WacoldoWeb**:

- **`api-gateway`** — punto único de entrada (RBAC, validación JWT, HMAC interno, rate limiting, resiliencia, TLS).
- **`iniciosesion-service`** — autenticación (login), emisión/validación de JWT y **revocación**.
- **`registro-usuarios-service`** — registro de usuarios, perfiles, roles y **anti-IDOR** de direcciones.

> Los demás dominios (catálogo, carrito, pedidos, pagos y soporte) **no forman parte de este repositorio todavía**; se incorporarán de forma progresiva. Sus directorios no se versionan aquí.

## Stack

| Categoría | Tecnología |
|---|---|
| Lenguaje | Java 25 |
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
| `api-gateway` | `8080` | `/api/v1/**` | Enrutamiento, RBAC, validación JWT, HMAC interno, rate limit, circuit breaker, CORS, TLS |
| `iniciosesion-service` | `8086` | `/api/v1/auth` | Login/logout, JWT (emisión/validación), revocación por `jti`, recuperación de contraseña |
| `registro-usuarios-service` | `8081` | `/api/v1/usuarios` | Registro, perfiles, roles, direcciones y anti-IDOR |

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

- `docker/postgres/initdb/01-databases.sql` crea `usuarios_db` e `iniciosesion_db`.
- Cada servicio apunta a `jdbc:postgresql://127.0.0.1:5432/<db>` y crea sus tablas con `ddl-auto=update`.

## Cómo ejecutar

Requisitos: **JDK 25**, **Maven 3.9+** y **Docker**.

```bash
# 1) PostgreSQL
docker compose up -d postgres

# 2) Secretos (dev) — mismos valores en gateway y servicios
export JWT_SECRET="cambia-esto-por-un-secreto-de-al-menos-32-bytes"
export INTERNAL_HMAC_SECRET="cambia-esto-por-un-secreto-interno-de-al-menos-32-bytes"

# 3) Autenticación y usuarios (ejecutan el seed al iniciar)
cd iniciosesion-service     && mvn spring-boot:run   # :8086
cd registro-usuarios-service && mvn spring-boot:run  # :8081

# 4) API Gateway (punto único de entrada)
cd api-gateway              && mvn spring-boot:run   # :8080
```

El frontend **WacoldoWeb** consume `http://localhost:8080/api/v1`
(`VITE_ENABLE_MICROSERVICES=true` y `VITE_API_GATEWAY_URL=http://localhost:8080/api/v1`).

### Stack completo con Docker

```bash
docker compose -f docker-compose.services.yml up --build
```

### TLS en el gateway (opcional)

```bash
bash scripts/gen-tls.sh
GATEWAY_TLS_ENABLED=true mvn spring-boot:run
curl -k https://localhost:8080/actuator/health
```

## Pruebas

- `mvn test` sobre el reactor de **3 módulos** (suite completa en verde).
- **E2E**: `scripts/e2e-test.sh` valida login, RBAC, HMAC anti-bypass, registro, **anti-IDOR** y **revocación** contra los servicios reales (requiere PostgreSQL + los 3 servicios arriba).

## CI/CD (`.github/workflows/ci.yml`)

1. **build-test** — `mvn test` del reactor (3 módulos).
2. **e2e** — levanta PostgreSQL 15, arranca auth + registro + gateway y ejecuta `scripts/e2e-test.sh`.
3. **docker** — construye la imagen de cada servicio (`api-gateway`, `iniciosesion-service`, `registro-usuarios-service`).

## Pendientes antes de producción

1. **Secret manager gestionado** (Vault/AWS/GCP/Azure): el fail-fast ya está implementado.
2. **Migraciones** con Flyway/Liquibase (hoy `ddl-auto=update`).
3. **TLS gestionado + mTLS** interno.
4. **Cifrado en reposo / backups / retención** de PostgreSQL.
5. **Escaneo** de dependencias e imágenes (OWASP Dependency-Check / Trivy).

> Los servicios de catálogo, carrito, pedidos, pagos y soporte se incorporarán en el repositorio en próximas iteraciones.