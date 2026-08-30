#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
mkdir -p backups
file="backups/holos-$(date -u +%Y%m%dT%H%M%SZ).dump"
compose=(docker compose --env-file runtime.env -f compose.yaml)
trap 'rm -f "$file.partial"' EXIT
"${compose[@]}" exec -T postgres pg_dump -U holos -d holos -Fc > "$file.partial"
"${compose[@]}" exec -T postgres pg_restore --list < "$file.partial" > /dev/null
mv "$file.partial" "$file"
find backups -type f -name 'holos-*.dump' -mtime +7 -delete
echo "Verified backup: $file"
