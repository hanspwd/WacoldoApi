# 🚀 Cómo iniciar todo — Wacoldo (Backend + Web)

Guía paso a paso para levantar los **microservicios** (repo `WacoldoApi`, con **Docker**) y la
**web** (repo `WacoldoWeb`, con **`npm run dev`**), en **Linux** y **Windows**, sin errores.

> ⚠️ **Puertos:** usamos el bloque **`18xxx`** (no 8080/8086, que suelen estar bloqueados en redes
> institucionales). En Docker los puertos del host son `18080`, `18085`, `18086`, `18081`, `18087`,
> `18088`, `18089`, `15432` (Postgres) y la web en `18000`.

---

## 0) Estructura esperada
Los dos repos como **carpetas hermanas**:
```
Wacoldo/
├── WacoldoApi/     ← backend (7 microservicios + API Gateway + PostgreSQL)  → DOCKER
└── WacoldoWeb/     ← frontend (React + Vite)                                → npm run dev
```

---

## 1) Requisitos
- **Docker Engine + Docker Compose v2** (`docker compose version`).
- **Windows:** **Docker Desktop** con **WSL 2**.
- **Node 22 LTS con `npm`** (para la web). Verifica con `node -v` y `npm -v`.

---

## 2) Iniciar el motor de Docker (¡y permisos!)

> Error `failed to connect ... /var/run/docker.sock`: el **daemon no está arriba**.
> Error `permission denied ... /var/run/docker.sock`: tu usuario **no está en el grupo `docker`**.

### 🐧 Linux
```bash
sudo systemctl start docker        # enciende el daemon
sudo systemctl enable docker       # (opcional) al iniciar sesión
sudo usermod -aG docker $USER      # dar permisos (evita 'permission denied')
# -> CIERRA y ABRE sesión (o usa 'sudo docker ...') para que aplique
docker ps                          # debe listar sin error
```
Si no está instalado (Arch/CachyOS): `sudo pacman -S docker docker-compose` y luego `sudo systemctl start docker`.

### 🪟 Windows — Docker Desktop
1. Instala **Docker Desktop** (https://www.docker.com/products/docker-desktop) y reinicia.
2. Activa **WSL 2** (`Settings → General → "Use the WSL 2 based engine"`). Si falta WSL:
   PowerShell **admin** → `wsl --install` y reinicia.
3. **Abre Docker Desktop** y espera a **“Engine running”** (ballena, abajo-izquierda).
4. Verifica en **PowerShell**: `docker version` y `docker compose version`.

> 💡 Docker Desktop **es la GUI del mismo motor**: los contenedores que levantes por comandos
> **aparecen en la app** (pestaña **Containers** → logs/estado/CPU). Ideal para monitorear.

---

## 3) Secretos (opcional en desarrollo)

En **desarrollo arranca sin configurar nada**. Si quieres tus propios secretos (o preparar
producción), copia el ejemplo:
```bash
cp .env.example .env          # Linux/macOS/Git-Bash
```
```powershell
Copy-Item .env.example .env   # Windows PowerShell  (o en CMD: copy .env.example .env)
```
`.env` (en `.gitignore`) permite fijar `JWT_SECRET`, `INTERNAL_HMAC_SECRET` y `CORS_ALLOWED_ORIGINS`.
⚠️ En **producción**: secretos aleatorios (`openssl rand -hex 32`) y `APP_SECURITY_STRICT_SECRETS=true`.

---

## 4) Levantar los microservicios (Docker)

Parado en **`WacoldoApi`** (mismos comandos en Linux y Windows):
```bash
docker compose -f docker-compose.services.yml up -d --build
```
- **Primera vez:** construye 7 imágenes + Postgres (varios minutos). Las siguientes son rápidas.
- Espera ~30–60 s y verifica: `docker compose -f docker-compose.services.yml ps` → todo `Up`
  (Postgres `healthy`).
- Sin `-d` deja **todos los logs en primer plano**.

---

## 5) Levantar la web (NO necesita Docker)

Parado en **`WacoldoWeb`**:
```bash
cp .env.example .env     # (opcional) crea la config local
npm install
npm run dev
```
Abre **http://localhost:18000**.

> La web se conecta al gateway en **http://localhost:18080/api/v1** (ya configurado en `.env`).
> El **backend debe estar arriba** para que funcionen login, catálogo, pedidos y pago simulado.
>
> ⚠️ Si tu `node` no trae `npm` (p. ej. Arch): `sudo pacman -S npm` (o instala Node 22 LTS).
>
> (Alternativa "tipo producción" con Docker: `docker compose up --build` también sirve la web en
> `http://localhost:18000`, pero requiere que el backend esté arriba porque su nginx resuelve
> `api-gateway`.)

---

## 6) Puertos y URLs

El frontend y **todas las llamadas de API** usan el **API Gateway :18080**.
Los puertos de cada servicio sirven para **Swagger y health**.

| Servicio | Health | Swagger | Puerto |
|---|---|---|---|
| **API Gateway** (entrada) | http://localhost:18080/actuator/health | http://localhost:18080/doc/swagger-ui.html (todos) | 18080 |
| auth (`iniciosesion`) | http://localhost:18086/actuator/health | http://localhost:18086/doc/swagger-ui.html | 18086 |
| usuarios (`registro`) | http://localhost:18081/actuator/health | http://localhost:18081/doc/swagger-ui.html | 18081 |
| catálogo | http://localhost:18087/actuator/health | http://localhost:18087/doc/swagger-ui.html | 18087 |
| pedidos | http://localhost:18089/actuator/health | http://localhost:18089/doc/swagger-ui.html | 18089 |
| contacto | http://localhost:18088/actuator/health | http://localhost:18088/doc/swagger-ui.html | 18088 |
| pagos | http://localhost:18085/actuator/health | http://localhost:18085/doc/swagger-ui.html | 18085 |
| PostgreSQL | — | — | 15432 |
| **Web** (Vite) | http://localhost:18000 | — | 18000 |

> ⚠️ **Llamar a los puertos de servicio DIRECTAMENTE** (p. ej. `curl localhost:18087/api/v1/productos`)
> devuelve **401**: el `InternalRequestGuard` exige la firma HMAC (anti-bypass). **Para APIs usa
> siempre el gateway :18080** con `Authorization: Bearer <JWT>`. Los puertos directos son solo para
> **/actuator/health** y **/doc/swagger-ui** (exentos de HMAC) → por eso en Swagger "Try it out" da 401.

---

## 7) Monitoreo manual

```bash
# Estado y logs (Linux/Windows, mismos comandos)
docker compose -f docker-compose.services.yml ps
docker compose -f docker-compose.services.yml logs -f
docker compose -f docker-compose.services.yml logs -f pedidos-service
docker compose -f docker-compose.services.yml logs -f api-gateway
docker stats
```

Health de todos de una vez:
```bash
# Linux / Git-Bash
for p in 18080 18081 18086 18087 18088 18089 18085; do printf "%-6s " $p; curl -s localhost:$p/actuator/health; echo; done
```
```powershell
# Windows PowerShell
foreach ($p in 18080,18081,18086,18087,18088,18089,18085) {
  try { $r = Invoke-RestMethod "http://localhost:$p/actuator/health"; "$p  $($r.status)" }
  catch { "$p  DOWN" }
}
```

### 🪟 Windows — desde la app Docker Desktop (visual)
1. Abre **Docker Desktop** → pestaña **Containers**.
2. Clic en un contenedor → **Logs** (en vivo), **Stats** (CPU/RAM) y **Terminal**.
3. Los contenedores de `docker compose ... up -d` **aparecen aquí automáticamente**.

---

## 8) Prueba rápida por API (a través del gateway)

### 🐧 Linux / Git-Bash
```bash
TOKEN=$(curl -s -X POST localhost:18080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"correo":"superadmin@duoc.cl","contrasena":"super123"}' \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')

curl -s localhost:18080/api/v1/productos | head -c 300; echo                     # catálogo (público)
curl -s localhost:18080/api/v1/usuarios/personal-y-clientes \
  -H "Authorization: Bearer $TOKEN" | head -c 300; echo                          # usuarios (super-admin)
```

### 🪟 Windows PowerShell
```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:18080/api/v1/auth/login `
  -ContentType 'application/json' -Body '{"correo":"superadmin@duoc.cl","contrasena":"super123"}'
$h = @{ Authorization = "Bearer $($login.token)" }
Invoke-RestMethod http://localhost:18080/api/v1/productos | Select-Object -First 3
Invoke-RestMethod http://localhost:18080/api/v1/usuarios/personal-y-clientes -Headers $h
```

### Cuentas seed
| Correo | Contraseña | Rol |
|---|---|---|
| `superadmin@duoc.cl` | `super123` | SuperAdmin |
| `admin@duoc.cl` | `admin123` | Administrador |
| `vendedor@duoc.cl` | `vende123` | Vendedor |

Los **clientes** se registran desde `/registro` en la web.

### Flujo en la web (http://localhost:18000)
Registrarse/entrar como cliente → catálogo (:18087) → carrito → **Ir a pagar** → pantalla de
**pasarela simulada** → **Aprobar** (pedido **PAGADO**) o **Rechazar** (pedido **CANCELADA** +
stock repuesto) → sección **Contacto** (:18088).

---

## 9) Apagar / reiniciar
```bash
# Backend
docker compose -f docker-compose.services.yml down       # baja contenedores (conserva la BD)
docker compose -f docker-compose.services.yml down -v     # ADEMÁS borra la BD (reset total)
# Web: Ctrl+C en su terminal (o `pkill -f vite`)
```

---

## 10) Problemas comunes

| Síntoma | Solución |
|---|---|
| `failed to connect ... /var/run/docker.sock` | Daemon apagado: Linux `sudo systemctl start docker`; Windows abre **Docker Desktop**. |
| `permission denied ... /var/run/docker.sock` | Agrega tu usuario al grupo: `sudo usermod -aG docker $USER` y **re-inicia sesión** (o usa `sudo docker ...`). |
| Servicio que reinicia/se apaga | Mira sus logs (`... logs -f <servicio>`); suele ser **secretos** o **BD**. Si es BD: `down -v` y volver a subir. |
| `port is already allocated` | Hay algo usando ese puerto (p. ej. otro Docker/Postgres). Detén ese proceso. |
| `401` al probar un servicio por su puerto | Normal (HMAC). Usa el **gateway :18080** con `Bearer <JWT>`. |
| Web no conecta (CORS/errores) | El **backend debe estar arriba** en :18080; abre la web en **http://localhost:18000**. |
| **Windows**: `docker: command not found` | Reabre la terminal tras instalar Docker Desktop (PATH). |
| **Windows**: pide WSL 2 | PowerShell admin: `wsl --install`, reinicia, activa WSL 2 en Docker Desktop. |
| `npm: command not found` | Instala Node 22 LTS (incluye npm): Arch `sudo pacman -S npm`. |

---

## 11) Resumen para la presentación (Windows), 6 pasos
1. Abrir **Docker Desktop** → esperar **“Engine running”**.
2. En `WacoldoApi`: (opcional) `Copy-Item .env.example .env` → `docker compose -f docker-compose.services.yml up -d --build`.
3. **Docker Desktop → Containers** para ver todo “Up” + logs.
4. En `WacoldoWeb`: `npm install` → `npm run dev` → abrir **http://localhost:18000**.
5. Demostrar el flujo (login/registro cliente → compra → **pago simulado** aprobar/rechazar → contacto).
6. (Opcional) Mostrar health/estado de cada servicio en `http://localhost:180<x>/actuator/health`.