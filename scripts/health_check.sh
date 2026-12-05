#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_FILE="${LOG_FILE:-$SCRIPT_DIR/../logs/health.log}"
APP_URL="${APP_URL:-http://localhost:8080}"
ENDPOINT="${ENDPOINT:-$APP_URL/actuator/health}"

mkdir -p "$(dirname "$LOG_FILE")"

log() {
  echo "[$(date '+%Y-%m-%d %H:%M:%S')] $*" | tee -a "$LOG_FILE"
}

if ! command -v curl >/dev/null 2>&1; then
  log "ERROR: curl no está disponible en PATH."
  exit 1
fi

STATUS="$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 "$ENDPOINT" || true)"

if [ "$STATUS" = "200" ]; then
  log "OK: $ENDPOINT respondió HTTP 200."
  exit 0
fi

log "ERROR: $ENDPOINT respondió HTTP ${STATUS:-000}."
exit 1
