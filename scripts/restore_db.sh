#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_FILE="${LOG_FILE:-$SCRIPT_DIR/../logs/restore.log}"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-colegio_db}"
DB_USER="${DB_USER:-usr_admin}"

mkdir -p "$(dirname "$LOG_FILE")"

log() {
  echo "[$(date '+%Y-%m-%d %H:%M:%S')] $*" | tee -a "$LOG_FILE"
}

if [ $# -lt 1 ] && [ -z "${BACKUP_FILE:-}" ]; then
  echo "Uso: $0 <archivo.dump>"
  echo "   o: BACKUP_FILE=<archivo.dump> $0"
  exit 1
fi

BACKUP_FILE="${1:-${BACKUP_FILE}}"

if [ ! -f "$BACKUP_FILE" ]; then
  log "ERROR: no existe el archivo $BACKUP_FILE"
  exit 1
fi

if ! command -v pg_restore >/dev/null 2>&1; then
  log "ERROR: pg_restore no está disponible en PATH."
  exit 1
fi

if [ -z "${DB_PASSWORD:-}" ]; then
  log "ERROR: la variable DB_PASSWORD es obligatoria."
  exit 1
fi

if [ "${FORCE:-0}" != "1" ]; then
  read -r -p "Esto reemplazará los datos de $DB_NAME. ¿Continuar? (s/N): " confirm
  case "$confirm" in
    s|S|si|SI|sí|SÍ) ;;
    *) log "Restauración cancelada por el usuario."; exit 0 ;;
  esac
fi

log "Restaurando $BACKUP_FILE en $DB_NAME ($DB_HOST:$DB_PORT)"
if PGPASSWORD="$DB_PASSWORD" pg_restore --clean --if-exists --no-owner \
    -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" "$BACKUP_FILE"; then
  log "Restauración finalizada correctamente."
else
  log "ERROR: pg_restore reportó errores. Revise el detalle anterior."
  exit 1
fi
