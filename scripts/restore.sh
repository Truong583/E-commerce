#!/usr/bin/env bash
set -euo pipefail

# Prostore PostgreSQL Restore & Verification Script
# Usage: ./scripts/restore.sh <path_to_backup.sql_or_sql.gz> [target_db_name]

if [ $# -lt 1 ]; then
  echo "Usage: $0 <backup_file.sql|.sql.gz> [target_db]" >&2
  exit 1
fi

BACKUP_FILE="$1"
TARGET_DB="${2:-${POSTGRES_DB:-prostore_restore_test}}"
DB_CONTAINER="${POSTGRES_CONTAINER:-prostore-db}"
DB_USER="${POSTGRES_USER:-prostore_user}"

if [ ! -f "$BACKUP_FILE" ]; then
  echo "[restore] ERROR: Backup file not found: $BACKUP_FILE" >&2
  exit 1
fi

echo "[restore] Recreating target database '${TARGET_DB}' on '${DB_CONTAINER}'..."
docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d postgres -v ON_ERROR_STOP=1 \
  -c "DROP DATABASE IF EXISTS ${TARGET_DB};"
docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d postgres -v ON_ERROR_STOP=1 \
  -c "CREATE DATABASE ${TARGET_DB};"

echo "[restore] Restoring from '${BACKUP_FILE}'..."
if [[ "$BACKUP_FILE" == *.gz ]]; then
  gunzip -c "$BACKUP_FILE" | docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$TARGET_DB" -v ON_ERROR_STOP=1
else
  cat "$BACKUP_FILE" | docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$TARGET_DB" -v ON_ERROR_STOP=1
fi

echo "[restore] Verifying core table row counts in '${TARGET_DB}':"
docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$TARGET_DB" -v ON_ERROR_STOP=1 -c "
SELECT 'roles' AS table_name, COUNT(*) AS rows FROM roles
UNION ALL SELECT 'categories', COUNT(*) FROM categories
UNION ALL SELECT 'products', COUNT(*) FROM products
UNION ALL SELECT 'users', COUNT(*) FROM users
UNION ALL SELECT 'orders', COUNT(*) FROM orders
UNION ALL SELECT 'audit_logs', COUNT(*) FROM audit_logs;
"
echo "[restore] Completed successfully."

