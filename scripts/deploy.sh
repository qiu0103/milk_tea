#!/usr/bin/env bash
# 服务器上执行：拉取最新代码并重建 Compose 服务。
# 用法：在 /opt/milk_tea 下执行  bash scripts/deploy.sh
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "ERROR: missing $ROOT_DIR/.env — copy from .env.example and fill secrets first."
  exit 1
fi

echo "==> git pull"
git pull --ff-only

echo "==> docker compose up -d --build"
docker compose up -d --build

echo "==> waiting for backend health"
for i in $(seq 1 60); do
  if docker compose exec -T backend curl -fsS "http://127.0.0.1:8080/actuator/health" >/dev/null 2>&1; then
    echo "backend healthy"
    docker compose ps
    exit 0
  fi
  sleep 5
done

echo "ERROR: backend did not become healthy in time"
docker compose ps
docker compose logs --tail=80 backend || true
exit 1
