#!/usr/bin/env bash
set -euo pipefail

# Prostore Fast Rollback Script
# Usage: ./scripts/rollback.sh <previous_safe_image_tag>

if [ $# -lt 1 ]; then
  echo "Usage: $0 <previous_safe_image_tag>" >&2
  exit 1
fi

export IMAGE_TAG="$1"
COMPOSE_FILE="${COMPOSE_FILE:-infra/compose/docker-compose.prod.yml}"
ENV_FILE="${ENV_FILE:-infra/compose/.env}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "[rollback] Rolling back application images to IMAGE_TAG=${IMAGE_TAG}..."
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" pull backend frontend
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" up -d backend frontend

"$SCRIPT_DIR/verify.sh" "$COMPOSE_FILE" "$ENV_FILE"
echo "[rollback] Rollback to ${IMAGE_TAG} verified."

