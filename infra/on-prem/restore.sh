#!/usr/bin/env bash
set -euo pipefail

# Restores a backup produced by backup.sh into the running `postgres` service, replacing its
# current contents. Run from this directory (infra/on-prem):
#
#   ./restore.sh backups/holos-postgres-20260101T020000Z.dump
#
# Destructive by design (drops and recreates the schema before restoring) -- requires typing
# "yes" to confirm rather than accepting -y/--force, since this script is run rarely enough that
# a scriptable bypass isn't worth the risk of a mistyped cron job wiping production data.

dump_file="${1:?Usage: ./restore.sh <path-to-dump-file>}"
if [ ! -f "$dump_file" ]; then
  echo "No such file: $dump_file" >&2
  exit 1
fi

echo "This will REPLACE all data in the running holos database with the contents of:"
echo "  $dump_file"
read -r -p "Type 'yes' to continue: " confirmation
if [ "$confirmation" != "yes" ]; then
  echo "Aborted."
  exit 1
fi

echo "Stopping the app so it isn't querying the database mid-restore..."
docker compose stop app

echo "Restoring..."
docker compose exec -T postgres pg_restore -U holos -d holos --clean --if-exists --no-owner < "$dump_file"

echo "Starting the app back up..."
docker compose start app
echo "Restore complete."
