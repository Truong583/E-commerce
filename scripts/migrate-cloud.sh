#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# Prostore Cloud Database Migration Script (Neon Serverless PostgreSQL)
# Strictly separate from VPS scripts/deploy.sh.
# Usage:
#   NEON_BACKEND_DATABASE_URL="postgresql://...neon.tech/prostore_be?sslmode=require" ./scripts/migrate-cloud.sh
# Optional initial staging seed:
#   RUN_SEED=true NEON_BACKEND_DATABASE_URL="..." ./scripts/migrate-cloud.sh
# ==============================================================================

: "${NEON_BACKEND_DATABASE_URL:?NEON_BACKEND_DATABASE_URL is required (use direct non-pooler Neon URL for prostore_be)}"

if ! command -v psql >/dev/null 2>&1; then
  echo "[migrate-cloud] ERROR: 'psql' client not found. Install postgresql-client or run SQL via Neon SQL Editor." >&2
  exit 1
fi

echo "[migrate-cloud] Ensuring schema_migrations table exists..."
psql "$NEON_BACKEND_DATABASE_URL" -v ON_ERROR_STOP=1 -c "
CREATE TABLE IF NOT EXISTS schema_migrations (
  version VARCHAR(255) PRIMARY KEY,
  applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);"

for migration in $(ls -1 database/migrations/V*.sql | sort); do
  version="$(basename "$migration")"
  applied="$(psql "$NEON_BACKEND_DATABASE_URL" -tAc "SELECT 1 FROM schema_migrations WHERE version = '${version}';")"
  if [ "$applied" = "1" ]; then
    echo "[migrate-cloud] Skipping already applied migration: $version"
    continue
  fi
  echo "[migrate-cloud] Applying $version..."
  psql "$NEON_BACKEND_DATABASE_URL" -v ON_ERROR_STOP=1 -f "$migration"
  psql "$NEON_BACKEND_DATABASE_URL" -v ON_ERROR_STOP=1 -c "INSERT INTO schema_migrations (version) VALUES ('${version}') ON CONFLICT (version) DO NOTHING;"
done

if [ "${RUN_SEED:-false}" = "true" ]; then
  echo "[migrate-cloud] Applying idempotent seed database/seeds/V2__seed_data.sql..."
  psql "$NEON_BACKEND_DATABASE_URL" -v ON_ERROR_STOP=1 -f "database/seeds/V2__seed_data.sql"
  echo "[migrate-cloud] WARNING: Change seeded admin password (admin@prostore.com) immediately on any public environment!"
fi

echo "[migrate-cloud] Completed cleanly."

