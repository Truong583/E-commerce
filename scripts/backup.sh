#!/usr/bin/env bash
set -euo pipefail

# Prostore PostgreSQL Backup Script (Idempotent & Safe)
# Usage: ./scripts/backup.sh [output_dir]

BACKUP_DIR="${1:-./backups}"
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-14}"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
DB_CONTAINER="${POSTGRES_CONTAINER:-prostore-db}"
DB_NAME="${POSTGRES_DB:-prostore}"
DB_USER="${POSTGRES_USER:-prostore_user}"

mkdir -p "$BACKUP_DIR"
BACKUP_FILE="${BACKUP_DIR}/prostore_${DB_NAME}_${TIMESTAMP}.sql.gz"

echo "[backup] Starting pg_dump from container '${DB_CONTAINER}' (db=${DB_NAME})..."
docker exec -i "$DB_CONTAINER" pg_dump -U "$DB_USER" -d "$DB_NAME" --no-owner --no-privileges \
  | gzip -c > "$BACKUP_FILE"

if [ ! -s "$BACKUP_FILE" ]; then
  echo "[backup] ERROR: Backup file is empty: $BACKUP_FILE" >&2
  rm -f "$BACKUP_FILE"
  exit 1
fi

echo "[backup] Success: $BACKUP_FILE ($(wc -c < "$BACKUP_FILE") bytes)"

# Prune old backups safely
find "$BACKUP_DIR" -name "prostore_*.sql.gz" -type f -mtime +"$RETENTION_DAYS" -delete 2>/dev/null || true
echo "[backup] Completed."

