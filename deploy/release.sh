#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
read -r API_IMAGE
export API_IMAGE

docker compose pull api
docker compose up --detach --remove-orphans --wait --wait-timeout 180
docker image prune --force
