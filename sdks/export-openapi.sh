#!/usr/bin/env bash
# Regenerates sdks/openapi.json from the real, running application -- never hand-edited.
# Starts the app (H2, mock providers, default demo admin credentials), pulls the "public"
# springdoc group (see com.holos.config.OpenApiConfig.publicApi), and stops it again.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "Building and starting the app..."
mvn -q -o spring-boot:run > /tmp/holos-openapi-export.log 2>&1 &
APP_PID=$!
trap 'kill "$APP_PID" 2>/dev/null || true' EXIT

for _ in $(seq 1 40); do
  if curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/health 2>/dev/null | grep -q 200; then
    break
  fi
  sleep 3
done

if ! curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/health 2>/dev/null | grep -q 200; then
  echo "App did not start in time -- see /tmp/holos-openapi-export.log" >&2
  exit 1
fi

echo "Fetching the public API group..."
curl -sf -u admin:admin http://localhost:8080/api-docs/public | python3 -m json.tool > sdks/openapi.json

echo "Wrote sdks/openapi.json ($(wc -l < sdks/openapi.json) lines)"
