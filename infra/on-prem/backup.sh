#!/usr/bin/env bash
set -euo pipefail

# Backs up the on-prem Postgres database to a timestamped, compressed pg_dump custom-format
# file. Run from this directory (infra/on-prem), or set BACKUP_DIR to run it from anywhere --
# e.g. as a cron job: 0 2 * * * BACKUP_DIR=/srv/holos/backups /srv/holos/on-prem/backup.sh
#
# Custom format (-Fc), not plain SQL: it's compressed, and pg_restore can selectively restore
# from it (a single table, schema-only, etc.) rather than only "run the whole file."

: "${BACKUP_DIR:=$(dirname "$0")/backups}"
: "${RETENTION_DAYS:=30}"

mkdir -p "$BACKUP_DIR"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
out_file="$BACKUP_DIR/holos-postgres-$timestamp.dump"

echo "Backing up Postgres to $out_file"
docker compose exec -T postgres pg_dump -U holos -d holos -Fc > "$out_file"

# Fails loudly rather than leaving a truncated, unusable dump file behind if pg_dump's own exit
# code was somehow lost across the pipe -- pg_restore --list is a real integrity check, not
# just a file-exists check, since a genuinely corrupt custom-format dump fails to list too.
docker run --rm -i --network none -v "$out_file:/backup.dump:ro" postgres:16-alpine \
  pg_restore --list /backup.dump > /dev/null
echo "Backup verified: $out_file"

find "$BACKUP_DIR" -name 'holos-postgres-*.dump' -mtime "+$RETENTION_DAYS" -delete
echo "Pruned backups older than $RETENTION_DAYS days"
