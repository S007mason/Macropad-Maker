#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/.."
(cd backend && mvn -q package -DskipTests)
(cd frontend && npm ci && npm run build)
