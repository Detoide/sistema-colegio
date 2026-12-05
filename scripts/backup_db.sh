#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKUP_DIR="${BACKUP_DIR:-$SCRIPT_DIR/../backups}"
LOG_FILE="${LOG_FILE:-$SCRIPT_DIR/../logs/backup.log}"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-colegio_db}"
DB_USER="${DB_USER:-usr_admin}"
RETENTION_DAYS="${RETENTION_DAYS:-7}"

mkdir -p "$BACKUP_DIR" "$(dirname "$LOG_FILE")"

log() {
  echo "[$(date '+%Y-%m-%d %H:%M:%S')] $*" | tee -a "$LOG_FILE"
}

if ! command -v pg_dump >/dev/null 2>&1; then
  log "ERROR: pg_dump no está disponible en PATH."
  exit 1
fi

if [ -z "${DB_PASSWORD:-}" ]; then
  log "ERROR: la variable DB_PASSWORD es obligatoria."
  exit 1
fi

if command -v psql >/dev/null 2>&1; then
  if PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -tAc \
      "SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
       WHERE c.relkind = 'S' AND n.nspname = 'public'
         AND NOT has_sequence_privilege(current_user, c.oid, 'SELECT') LIMIT 1" 2>/dev/null | grep -q 1; then
    log "ERROR: $DB_USER no tiene SELECT sobre las secuencias; pg_dump no puede respaldarlas."
    log "Ejecuta como postgres: GRANT SELECT, USAGE ON ALL SEQUENCES IN SCHEMA public TO rol_admin;"
    exit 1
  fi
fi

TIMESTAMP="$(date '+%Y%m%d_%H%M%S')"
BACKUP_FILE="$BACKUP_DIR/${DB_NAME}_${TIMESTAMP}.dump"

log "Iniciando backup de $DB_NAME en $DB_HOST:$DB_PORT"
if PGPASSWORD="$DB_PASSWORD" pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" \
    -d "$DB_NAME" -Fc -f "$BACKUP_FILE"; then
  log "Backup generado: $BACKUP_FILE"
else
  log "ERROR: pg_dump falló."
  exit 1
fi

if [ -f "$BACKUP_FILE" ]; then
  SIZE="$(du -h "$BACKUP_FILE" | cut -f1)"
  log "Tamaño del backup: $SIZE"
else
  log "ERROR: no se generó el archivo de backup."
  exit 1
fi

find "$BACKUP_DIR" -type f -name "${DB_NAME}_*.dump" -mtime +"$RETENTION_DAYS" -print0 |
  while IFS= read -r -d '' old_backup; do
    rm -f "$old_backup"
    log "Backup antiguo eliminado: $old_backup"
  done

log "Backup finalizado correctamente."
