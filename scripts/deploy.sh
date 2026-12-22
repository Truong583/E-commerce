#!/usr/bin/env bash
set -euo pipefail

# Prostore Safe Production Deployment Script
# Usage: IMAGE_TAG=<sha_or_semver> ./scripts/deploy.sh

COMPOSE_FILE="${COMPOSE_FILE:-infra/compose/docker-compose.prod.yml}"
ENV_FILE="${ENV_FILE:-infra/compose/.env}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ ! -f "$ENV_FILE" ]; then
  echo "[deploy] ERROR: Missing env file '$ENV_FILE'. Copy from infra/compose/.env.example first." >&2
  exit 1
fi

set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

: "${IMAGE_TAG:?IMAGE_TAG must be set (e.g. commit SHA, never rely blindly on latest)}"

echo "[deploy] Step 1/5: Pre-deploy DB backup..."
if docker ps --format '{{.Names}}' | grep -q "^${POSTGRES_CONTAINER:-prostore-db}$"; then
  "$SCRIPT_DIR/backup.sh" ./backups
else
  echo "[deploy] DB container not running yet; skipping backup."
fi

echo "[deploy] Step 2/5: Pulling tagged images (IMAGE_TAG=${IMAGE_TAG})..."
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" pull

echo "[deploy] Step 3/5: Starting PostgreSQL & applying versioned SQL migrations..."
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" up -d database
DB_CONTAINER="${POSTGRES_CONTAINER:-prostore-db}"

docker exec -i "$DB_CONTAINER" psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "
CREATE TABLE IF NOT EXISTS schema_migrations (
  version VARCHAR(255) PRIMARY KEY,
  applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);"

for migration in $(ls -1 database/migrations/V*.sql | sort); do
  version="$(basename "$migration")"
  applied="$(docker exec -i "$DB_CONTAINER" psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -tAc "SELECT 1 FROM schema_migrations WHERE version = '${version}';")"
  if [ "$applied" = "1" ]; then
    echo "[deploy] Skipping already applied migration: $version"
    continue
  fi
  echo "[deploy] Applying $version..."
  docker exec -i "$DB_CONTAINER" psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 < "$migration"
  docker exec -i "$DB_CONTAINER" psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "INSERT INTO schema_migrations (version) VALUES ('${version}') ON CONFLICT (version) DO NOTHING;"
done

echo "[deploy] Step 4/5: Starting backend & frontend services..."
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" up -d

echo "[deploy] Step 5/5: Running smoke verification..."
"$SCRIPT_DIR/verify.sh" "$COMPOSE_FILE" "$ENV_FILE"
echo "[deploy] Release ${IMAGE_TAG} deployed cleanly."

