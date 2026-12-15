#!/usr/bin/env bash
# Stops laboratory containers and removes local build output. Does not delete results unless --results is passed.
set -euo pipefail
source "$(dirname "$0")/env.sh"
if [[ "${1:-}" == "--results" ]]; then
  find results -mindepth 1 -maxdepth 2 -type d -name 'task-*' -exec rm -rf {} +
fi
if command -v docker >/dev/null 2>&1; then
  docker compose down --remove-orphans || true
fi
./mvnw -q clean || true
echo "Cleanup finished."
