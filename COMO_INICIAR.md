# 🚀 Cómo iniciar todo — Wacoldo (Backend + Web)

Guía para levantar los **microservicios** (repo `WacoldoApi`) y la **web** (repo `WacoldoWeb`)
con Docker, tanto en **Linux** como en **Windows**, y cómo **monitorear** que todo funcione.

---

## 0) Estructura esperada

Los dos repos deben estar como **carpetas hermanas**:

```
Wacoldo/
├── WacoldoApi/     ← backend: 7 módulos Spring Boot + PostgreSQL
└── WacoldoWeb/     ← frontend: React + Vite
```

---

## 1) Requisitos

- **Docker Engine + Docker Compose v2** → verifica con `docker compose version`.
- **Windows**: **Docker Desktop** con backend **WSL 2**.
- (Opcional, solo si corres la web sin Docker) **Node 22 LTS** con `npm`.

---

## 2) Iniciar el motor de Docker (¡primero!)

> El error `failed to connect to the docker API at unix:///var/run/docker.sock ... daemon is running`
> significa **que el motor (daemon) de Docker no está encendido**, no un problema del proyecto.

### 🐧 Linux
```bash
sudo systemctl start docker      # enciende el daemon
sudo systemctl enable docker     # (opcional) arrancar al iniciar sesión
# (opcional) usar docker sin sudo:
sudo usermod -aG docker $USER    # luego cierra sesión y vuelve a entrar
docker version                   # debe mostrar "Server: Docker Engine ..."
```
Si no está instalado (Arch/CachyOS): `sudo pacman -S docker docker-compose` y luego `sudo systemctl start docker`.

### 🪟 Windows — Docker Desktop
1. Instala **Docker Desktop**: <https://www.docker.com/products/docker-desktop> y reinicia el PC.
2. Usa el motor **WSL 2**: `Settings → General → "Use the WSL 2 based engine"` ✔.
   Si falta WSL, en PowerShell **como administrador**: `wsl --install` y reinicia.
3. **Abre Docker Desktop** y espera a que el ícono de ballena (abajo-izquierda) diga **“Engine running”**.
   Mientras la app no esté corriendo, **todo comando falla** con el error del socket.
4. Verifica en **PowerShell**:
   ```powershell
   docker version
   docker compose version
   ```

> 💡 **Docker Desktop ES la interfaz gráfica del mismo motor.** Los contenedores que levantes por
> comandos **aparecen también en la app** → pestaña **Containers**, donde puedes ver **estado, logs,
> CPU y RAM** con clics. Ideal para **monitorear durante la presentación**.

---

## 3) Secretos (opcional en desarrollo)

En **desarrollo arranca sin configurar nada** (usa secretos internos de ejemplo y `strict-secrets` en `false`).
Opcional: si quieres tus propios secretos (o preparar producción), copia el ejemplo que ya viene en el repo:

```bash
# Linux / macOS / Git-Bash
cp .env.example .env
```
```powershell
# Windows PowerShell   (o en CMD: copy .env.example .env)
Copy-Item .env.example .env
```
`.env.example` trae valores de **desarrollo** válidos y el CORS para `localhost:3000`.
Puedes editarlos si quieres (⚠️ **solo desarrollo**; en producción usa aleatorios, p. ej. `openssl rand -hex 32`).
`.env` está en `.gitignore` (no se versiona). Alternativa por shell (si no usas `.env`):
- **Linux (bash):** `export JWT_SECRET='...'` y `export INTERNAL_HMAC_SECRET='...'`
- **Windows (PowerShell):** `$env:JWT_SECRET="..."` y `$env:INTERNAL_HMAC_SECRET="..."`
- **Windows (CMD):** `set JWT_SECRET=...` y `set INTERNAL_HMAC_SECRET=...`

> ⚠️ Todos los servicios comparten `INTERNAL_HMAC_SECRET` y el gateway+auth comparten `JWT_SECRET`,
> por eso se definen una sola vez.

---

## 4) Levantar backend (microservicios)

Los comandos son **los mismos** en Linux y Windows. Parado en `WacoldoApi`:

```bash
cd WacoldoApi
docker compose -f docker-compose.services.yml up --build
```
- **Primera vez:** construye 7 imágenes + Postgres (varios minutos). Después es casi instantáneo.
- `up` (sin `-d`) deja **todos los logs en primer plano** (cómodo para ver arrancar todo).
- En **segundo plano**:
  ```bash
  docker compose -f docker-compose.services.yml up -d --build
  ```
- El orden está resuelto con `depends_on` (Postgres healthy → servicios → gateway). Espera a leer
  `Started ...Application` de cada servicio en los logs (~30–60 s).

PowerShell: idéntico (`docker compose -f docker-compose.services.yml up --build`).

---

## 5) Levantar la web (frontend)

La web se **compila dentro de Docker** (no necesitas Node en el host):

```bash
cd WacoldoWeb
docker compose up --build
```
Abre en el navegador: **http://localhost:3000**

> Alternativa modo desarrollo (hot-reload), solo si tienes **Node 22 + npm**:
> ```bash
> cd WacoldoWeb
> npm install
> npm run dev      # http://localhost:3000
> ```

---

## 6) Puertos y URLs

El frontend y **todas las llamadas de API** usan el **API Gateway (:8080)**.
Los puertos de cada servicio sirven para **Swagger y health**.

| Servicio | Health (navegador) | Swagger | Puerto |
|---|---|---|---|
| **API Gateway** (entrada) | http://localhost:8080/actuator/health | — | 8080 |
| auth (`iniciosesion`) | http://localhost:8086/actuator/health | http://localhost:8086/doc/swagger-ui.html | 8086 |
| usuarios (`registro`) | http://localhost:8081/actuator/health | http://localhost:8081/doc/swagger-ui.html | 8081 |
| catálogo | http://localhost:8087/actuator/health | http://localhost:8087/doc/swagger-ui.html | 8087 |
| pedidos | http://localhost:8089/actuator/health | http://localhost:8089/doc/swagger-ui.html | 8089 |
| contacto | http://localhost:8088/actuator/health | http://localhost:8088/doc/swagger-ui.html | 8088 |
| pagos | http://localhost:8085/actuator/health | http://localhost:8085/doc/swagger-ui.html | 8085 |
| PostgreSQL | — | — | 5432 |

> ⚠️ **Llamar a los puertos de servicio directamente (p. ej. `curl localhost:8087/api/v1/productos`)
> devuelve 401**: el `InternalRequestGuard` exige la firma HMAC (anti-bypass). **Para APIs usa siempre
> el gateway :8080** con el `Authorization: Bearer <JWT>`. Los puertos directos son solo para
> **/actuator/health** y **/doc/swagger-ui** (exentos de HMAC). Por eso, en Swagger el botón
> "Try it out" dará 401 — prueba las APIs por `curl` contra :8080.

---

## 7) Monitoreo manual

### 🐧 Linux (bash) / 🪟 Windows (PowerShell)
```bash
# Estado de los contenedores
docker compose -f docker-compose.services.yml ps

# Logs en vivo (todos / un servicio)
docker compose -f docker-compose.services.yml logs -f
docker compose -f docker-compose.services.yml logs -f pedidos-service
docker compose -f docker-compose.services.yml logs -f api-gateway

# Consumo de recursos en vivo
docker stats
```

Health de todos de una vez:
```bash
# Linux / Git-Bash
for p in 8080 8081 8086 8087 8088 8089 8085; do printf "%-5s " $p; curl -s localhost:$p/actuator/health; echo; done
```
```powershell
# Windows PowerShell
foreach ($p in 8080,8081,8086,8087,8088,8089,8085) {
  try { $r = Invoke-RestMethod "http://localhost:$p/actuator/health"; "$p  $($r.status)" }
  catch { "$p  DOWN" }
}
```

### 🪟 Windows — desde la app Docker Desktop (muy visual para presentar)
1. Abre **Docker Desktop**.
2. Pestaña **Containers**: verás `wacoldo-postgres`, `wacoldo-api-gateway`, y los `./pedidos-service`, etc.
3. Haz clic en un contenedor → botón **Logs** (streaming), **Stats** (CPU/RAM) y **Terminal**.
4. Los contenedores levantados por `docker compose ... up -d` en PowerShell **aparecen aquí solos**.

> Tip: en la presentación, deja `docker compose ... up` en una terminal (logs en vivo) **y** Docker
> Desktop abierto para mostrar el estado con la GUI.

---

## 8) Prueba rápida por API (a través del gateway)

### 🐧 Linux / Git-Bash
```bash
# login super-admin -> token
TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"correo":"superadmin@duoc.cl","contrasena":"super123"}' \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')

# catálogo (público)
curl -s localhost:8080/api/v1/productos | head -c 300; echo

# usuarios (solo super-admin)
curl -s localhost:8080/api/v1/usuarios/personal-y-clientes \
  -H "Authorization: Bearer $TOKEN" | head -c 300; echo
```

### 🪟 Windows PowerShell
```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/auth/login `
  -ContentType 'application/json' -Body '{"correo":"superadmin@duoc.cl","contrasena":"super123"}'
$h = @{ Authorization = "Bearer $($login.token)" }

Invoke-RestMethod http://localhost:8080/api/v1/productos | Select-Object -First 3
Invoke-RestMethod http://localhost:8080/api/v1/usuarios/personal-y-clientes -Headers $h
```

### Cuentas seed (se crean al primer arranque)
| Correo | Contraseña | Rol |
|---|---|---|
| `superadmin@duoc.cl` | `super123` | SuperAdmin |
| `admin@duoc.cl` | `admin123` | Administrador |
| `vendedor@duoc.cl` | `vende123` | Vendedor |

Los **clientes** se registran desde `/registro` en la web.

### Flujo a probar en la web (http://localhost:3000)
Registrarse/entrar como cliente → catálogo (viene de :8087) → carrito → **Ir a pagar** → pantalla de
**pasarela simulada** → **Aprobar** (pedido **PAGADO**) o **Rechazar** (pedido **CANCELADA** + stock
repuesto) → sección **Contacto** (guarda en :8088).

---

## 9) Apagar / reiniciar

```bash
# Backend
docker compose -f docker-compose.services.yml down        # baja contenedores (conserva la BD)
docker compose -f docker-compose.services.yml down -v      # ADEMÁS borra la BD (reset total)

# Web
cd WacoldoWeb
docker compose down
```

---

## 10) Problemas comunes (troubleshooting)

| Síntoma | Causa / solución |
|---|---|
| `failed to connect to the docker API at unix:///var/run/docker.sock` | El **daemon** no está arriba: Linux → `sudo systemctl start docker`; Windows → **abre Docker Desktop** y espera “Engine running”. |
| `permission denied ... /var/run/docker.sock` | Tu usuario no está en el grupo **`docker`**. Linux: `sudo usermod -aG docker $USER` y **cierra y vuelve a abrir sesión** (o usa `sudo docker compose ...`). Windows: abre Docker Desktop. |
| ¿Cómo veo los logs de un servicio? | `docker compose -f docker-compose.services.yml logs -f <servicio>` (p. ej. `pedidos-service`, `api-gateway`, `iniciosesion-service`). |
| Un servicio entra en bucle / se apaga | Mira sus logs (fila de arriba) y la sección de secretos. Si es la BD, reinicia con `down -v` (sección 9). |
| Servicios que **reinician o se apagan** al arrancar | Faltan los **secretos** (`strict-secrets=true`): crea `WacoldoApi/.env` con `JWT_SECRET` y `INTERNAL_HMAC_SECRET`. Revisa `... logs -f <servicio>`. |
| `port is already allocated` / puerto ocupado | Hay algo usando el puerto (p. ej. un Postgres local en 5432 o un servicio en :8080). Detén ese proceso o cambia el mapeo en el compose. |
| `401` al llamar un servicio por su puerto | Normal (HMAC anti-bypass). **Usa el gateway :8080** con `Bearer <JWT>`. |
| Swagger “Try it out” da 401 | Igual: llama por el gateway :8080. Swagger en el puerto directo solo sirve para ver el contrato. |
| **Windows**: `docker: command not found` | Reabre la terminal tras instalar Docker Desktop (para tomar el PATH). |
| **Windows**: `docker compose` no existe | Usa Docker Desktop reciente (trae Compose v2). Verifica con `docker compose version`. (El viejo `docker-compose` con guion ya no se usa). |
| **Windows**: error pidiendo **WSL 2** | PowerShell admin: `wsl --install`, reinicia, y en Docker Desktop activa “Use the WSL 2 based engine”. |
| Frontend Docker falla en `npm ci` | Es un fallo de red en la construcción: reintenta `docker compose up --build`. (Docker necesita internet para descargar paquetes). |
| `localhost` no responde en Windows | Asegúrate de usar `http://localhost:...`; si otro servicio usa el mismo puerto, cámbialo. |

---

## 11) Resumen en 5 pasos (para la presentación en Windows)
1. Abrir **Docker Desktop** y esperar **“Engine running”**.
2. En `WacoldoApi`: (opcional) `cp .env.example .env`; y ejecutar
   `docker compose -f docker-compose.services.yml up -d --build`.
3. Abrir **Docker Desktop → Containers** para ver todo “Up” y sus logs.
4. En `WacoldoWeb`: `docker compose up --build` → abrir **http://localhost:3000**.
5. Demostrar el flujo (login cliente → compra → pago simulado → contacto) y, si quieres, el health de
   cada servicio en `http://localhost:<puerto>/actuator/health`.