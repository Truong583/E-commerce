#!/usr/bin/env bash
set -euo pipefail

# Prostore Runtime Health Verification Script
# Usage: ./scripts/verify.sh [compose_file] [env_file]

COMPOSE_FILE="${1:-infra/compose/docker-compose.prod.yml}"
ENV_FILE="${2:-infra/compose/.env}"
BACKEND_HEALTH_URL="${BACKEND_HEALTH_URL:-http://127.0.0.1:8080/actuator/health}"
FRONTEND_HEALTH_URL="${FRONTEND_HEALTH_URL:-http://127.0.0.1:3000/api/health}"

echo "[verify] Checking container status..."
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" ps

echo "[verify] Checking Backend health (${BACKEND_HEALTH_URL})..."
curl -fsS "$BACKEND_HEALTH_URL" | grep -q '"status":"UP"'

echo "[verify] Checking Frontend health (${FRONTEND_HEALTH_URL})..."
curl -fsS "$FRONTEND_HEALTH_URL" >/dev/null

echo "[verify] All runtime checks PASSED."

