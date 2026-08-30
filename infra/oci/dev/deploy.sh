#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
test -f runtime.env || { echo 'Create runtime.env with env.mjs first.' >&2; exit 1; }
chmod 600 runtime.env
docker run --rm --network none --memory 128m \
  -v "$PWD:/config:ro" node:22-bookworm-slim node /config/env.mjs validate /config/runtime.env
compose=(docker compose --env-file runtime.env -f compose.yaml)
"${compose[@]}" config --quiet
memory_bytes=$(docker info --format '{{.MemTotal}}')
if (( memory_bytes < 3000000000 )); then
  echo 'At least 3 GB available to Docker is required; use a 4-6 GB development VM.' >&2
  exit 1
fi
if [[ -n $("${compose[@]}" ps -q postgres) ]]; then
  bash backup.sh
fi
"${compose[@]}" up -d --wait --wait-timeout 300 app
curl --fail --silent --show-error "http://127.0.0.1:${HOST_MANAGEMENT_PORT:-8081}/actuator/health/readiness"
if [[ ${1:-} == --edge ]]; then
  "${compose[@]}" --profile edge run --rm --no-deps caddy caddy validate --config /etc/caddy/Caddyfile
  "${compose[@]}" --profile edge up -d --wait --wait-timeout 120 caddy
fi
echo 'Holos is healthy. Use --edge only on a VM without an existing port 80/443 web server.'
