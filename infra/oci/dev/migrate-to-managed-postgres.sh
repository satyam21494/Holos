#!/usr/bin/env bash
# B1 (docs/production-launch-roadmap.md): dumps the real local `postgres` container's database
# and restores it into a real managed OCI Database with PostgreSQL instance (provisioned via
# infra/oci/terraform/managed-services.tf's oci_psql_db_system). This is the data half of the
# cutover -- run it, verify the result (see the checklist this script prints at the end), THEN
# switch runtime.env's DATABASE_URL and redeploy with compose.managed-postgres.yaml. This script
# does not touch runtime.env, does not stop the local postgres container, and does not delete
# anything -- the cutover itself is a separate, deliberate step you take after verifying this
# succeeded.
#
# Intended to run ON the OCI VM (where compose.yaml's containers already run and can reach the
# managed instance over the private subnet) -- `--network host` below is a real Linux feature this
# script relies on; it does not work the same way in Docker Desktop for macOS, so running this
# from a laptop against a real target will very likely fail to connect even with correct
# credentials. Run it over SSH on the VM itself.
#
# Usage:
#   DATABASE_URL="jdbc:postgresql://<managed-host>:5432/<db>" \
#   DATABASE_USERNAME="<admin-user-from-postgres_username>" \
#   DATABASE_PASSWORD="<postgres_admin_password>" \
#   ./migrate-to-managed-postgres.sh
set -euo pipefail
cd "$(dirname "$0")"
umask 077

# A literal apostrophe inside a ${VAR:?word} message breaks bash's parser -- the "word" is
# re-parsed for quoting even inside an outer double-quoted string, so an unbalanced ' here reads
# as opening a new single-quoted string that never closes (verified live: this genuinely fails to
# parse with one, not a style preference). Every message below is phrased to avoid one.
: "${DATABASE_URL:?Set DATABASE_URL to the managed Postgres instance real jdbc:postgresql://host:port/db endpoint}"
: "${DATABASE_USERNAME:?Set DATABASE_USERNAME to the managed instance admin user, postgres_username in terraform.tfvars}"
: "${DATABASE_PASSWORD:?Set DATABASE_PASSWORD to the managed instance real admin password}"

# jdbc:postgresql://host:port/db[?params] -- pg_dump/pg_restore take a bare host/port/db, not a
# JDBC URL, so this parses the one shape this codebase's own DATABASE_URL always takes (see
# application.yml's prod profile) rather than a general-purpose JDBC URL parser.
target=${DATABASE_URL#jdbc:postgresql://}
target_host_port=${target%%/*}
target_host=${target_host_port%%:*}
target_port=${target_host_port##*:}
target_db=${target#*/}
target_db=${target_db%%\?*}

if [[ -z "$target_host" || -z "$target_port" || -z "$target_db" || "$target_host" == "$target" ]]; then
  echo "Could not parse host/port/db out of DATABASE_URL='$DATABASE_URL' -- expected jdbc:postgresql://host:port/db" >&2
  exit 1
fi

compose=(docker compose --env-file runtime.env -f compose.yaml)
mkdir -p backups
dump_file="backups/migration-$(date -u +%Y%m%dT%H%M%SZ).dump"
trap 'rm -f "$dump_file.partial"' EXIT

echo "Dumping the local postgres container's database..."
"${compose[@]}" exec -T postgres pg_dump -U holos -d holos -Fc > "$dump_file.partial"
"${compose[@]}" exec -T postgres pg_restore --list < "$dump_file.partial" > /dev/null
mv "$dump_file.partial" "$dump_file"
echo "Verified local dump: $dump_file ($(du -h "$dump_file" | cut -f1))"

echo "Restoring into ${target_host}:${target_port}/${target_db} ..."
docker run --rm -i \
  --network host \
  -e PGPASSWORD="$DATABASE_PASSWORD" \
  postgres:16-alpine \
  pg_restore --no-owner --no-privileges --clean --if-exists \
    -h "$target_host" -p "$target_port" -U "$DATABASE_USERNAME" -d "$target_db" \
  < "$dump_file"

cat <<EOF

Restore command completed. Before switching runtime.env's DATABASE_URL and redeploying:
  1. Compare row counts for a few real tables between the source and target (e.g.
     "SELECT count(*) FROM tenant" against both) -- pg_restore exiting 0 means every statement
     it ran succeeded, not that every row you expected is actually there.
  2. Confirm the app can reach $target_host:$target_port from the VM (the managed instance's
     private subnet/NSG rules must allow it) before pointing production at it.
  3. Keep this dump ($dump_file) until the cutover is verified in production.
EOF
