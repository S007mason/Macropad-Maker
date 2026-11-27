#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/.."
[ -f .env ] || cp .env.example .env
docker compose up --build -d
echo "Frontend: http://localhost:5173  |  API: http://localhost:8080"
