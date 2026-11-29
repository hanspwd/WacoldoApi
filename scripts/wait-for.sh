#!/usr/bin/env bash
# Espera hasta que un puerto TCP esté abierto.
# Uso: bash scripts/wait-for.sh <host> <puerto> <nombre> [intentos]
set -euo pipefail
HOST="${1:-localhost}"
PORT="${2:?puerto requerido}"
NAME="${3:-$HOST:$PORT}"
TRIES="${4:-90}"

for i in $(seq 1 "$TRIES"); do
  if (exec 3<>"/dev/tcp/$HOST/$PORT") 2>/dev/null; then
    exec 3>&- 3<&- 2>/dev/null || true
    echo "[ready] $NAME ($HOST:$PORT)"
    exit 0
  fi
  sleep 1
done
echo "[timeout] $NAME ($HOST:$PORT) no abrió"
exit 1