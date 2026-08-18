# Holos on-prem deployment

A self-contained Docker Compose stack for running Holos on a customer's own infrastructure — a
single VM or bare-metal host, not Kubernetes and not a cloud-managed database/cache/queue. This is
the deployment path for a site that cannot or will not put customer data on a public cloud; the
`infra/oci` and `infra/aws` directories cover the managed-Kubernetes path instead.

## What's here

| File | Purpose |
|---|---|
| `docker-compose.yml` | The app plus Postgres, Redis, Redpanda (Kafka-compatible), and Caddy (TLS reverse proxy) |
| `.env.example` | Every required setting, with no working defaults for secrets — copy to `.env` |
| `Caddyfile` | Reverse proxy config: automatic Let's Encrypt by default, see below for internal-only TLS |
| `holos.service` | A systemd unit so the stack starts on boot without a human running `docker compose up` |
| `backup.sh` / `restore.sh` | Postgres backup and restore, using `pg_dump`/`pg_restore` directly |

This is deliberately a *different* compose file from `infra/docker-compose.yml`, not the same one
reused with different flags: that one is for local development (builds the image from source,
publishes every port to the host, ships default `voice_agent`/`voice_agent` credentials for
convenience) and should never be pointed at a real customer's data.

## Prerequisites

- A host running Docker Engine 24+ and the Compose plugin (`docker compose version` should work).
- A published Holos container image (`CONTAINER_IMAGE` in `.env`) reachable from this host — either
  a registry pull or an image loaded via `docker load` for an air-gapped site.
- A public DNS record for the deployment's hostname, if using Caddy's automatic HTTPS (see
  "Internal-only TLS" below if the site has no public DNS or internet egress).
- At least 4 GB RAM and 20 GB disk free — `docker-compose.yml`'s own `mem_limit` values sum to
  about 4.25 GB; give the host meaningfully more than that for the OS and Docker's own overhead.

## Install

```bash
mkdir -p /srv/holos/on-prem
cp -r infra/on-prem/* /srv/holos/on-prem/
cd /srv/holos/on-prem
cp .env.example .env
# edit .env: fill in every value, following the generation instructions in its own comments
docker compose up -d
```

Flyway runs automatically the moment the `app` container starts — there is no separate migration
step, on first install or on any later upgrade. Watch it happen:

```bash
docker compose logs -f app
```

Once `docker compose ps` shows `app` as `healthy`, onboard the first tenant:

```bash
curl -u "$ADMIN_USERNAME:<the plaintext password matching ADMIN_PASSWORD's hash>" \
  -X POST https://<PUBLIC_DOMAIN>/api/v1/platform/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"your-tenant","displayName":"Your Bank","industry":"FINANCIAL_SERVICES"}'
```

To start the stack automatically on boot, install the systemd unit:

```bash
sudo cp holos.service /etc/systemd/system/holos.service
sudo systemctl daemon-reload
sudo systemctl enable --now holos.service
```

## Upgrading

```bash
# in .env, bump CONTAINER_IMAGE to the new version
docker compose pull app
docker compose up -d app
```

Flyway migrations run automatically against the existing database on that new container's startup,
the same as a fresh install — there is no separate migration command to run first. Roll back by
setting `CONTAINER_IMAGE` back to the previous tag and repeating the same two commands; this only
undoes the application code, not any Flyway migration that already ran, so a rollback that depends
on reversing a schema change needs a real restore from backup instead (see below).

## Backup and restore

```bash
./backup.sh                                  # writes infra/on-prem/backups/holos-postgres-<timestamp>.dump
./restore.sh backups/holos-postgres-<timestamp>.dump
```

`backup.sh` verifies the dump it just wrote with `pg_restore --list` before finishing, so a silent
partial-write failure is caught immediately rather than discovered during an actual disaster.
`restore.sh` stops the `app` container before restoring and starts it back up after — a restore
while the app is actively writing would otherwise race the very data being replaced.

Schedule `backup.sh` on a real interval — it isn't run automatically by anything in this directory:

```cron
0 2 * * * cd /srv/holos/on-prem && BACKUP_DIR=/srv/holos/backups ./backup.sh >> /var/log/holos-backup.log 2>&1
```

Back up `redis_data` and `redpanda_data` too if session continuity and undelivered outbox events
across a restore matter for a given site's recovery-point objective; `backup.sh` only covers
Postgres, the system of record — Redis here is a session cache (`agent.sessions.redis-*`), and a
lost or replayed Redpanda topic re-derives from the same Postgres-backed outbox table
(`OutboxEventRepository`), so neither is a hard requirement for a correct restore, only for a
faster one.

## Internal-only TLS

If this deployment has no public DNS record and no path to the internet for Caddy's automatic
Let's Encrypt (a real, common on-prem constraint), replace the Caddyfile's site block with a
customer-issued certificate instead:

```caddyfile
{$PUBLIC_DOMAIN} {
	tls /etc/caddy/certs/tls.crt /etc/caddy/certs/tls.key
	reverse_proxy app:8080 {
		flush_interval -1
	}
}
```

and mount the certificate directory into the `caddy` service in `docker-compose.yml`:

```yaml
    volumes:
      - ./Caddyfile:/etc/caddy/Caddyfile:ro
      - ./certs:/etc/caddy/certs:ro
      - caddy_data:/data
      - caddy_config:/config
```

## Security posture, and what this does not cover

- `APP_SECURITY_ENABLED=true` is hardcoded in `docker-compose.yml`, not left to `.env` — an on-prem
  deployment running with security disabled is a real misconfiguration, not a valid choice, so it
  isn't exposed as a knob to get wrong.
- Every port except 80/443 (Caddy) stays off the host's published ports entirely — Postgres, Redis,
  Redpanda, and the app's own 8080 are only reachable from other containers on the compose network.
  A site's external firewall should never need a rule for any of them.
- `.env.example`'s own comments require a real bcrypt-hashed password for every built-in account,
  not the `{noop}` plaintext prefix the local-dev compose defaults to for convenience.
- This directory does not cover: OS-level hardening of the host itself, disk encryption at rest,
  network segmentation beyond what Docker's own bridge network provides, log shipping to a SIEM
  (see `LOG_DESTINATION` in the main `application.yml` if a site needs one), or a WAF in front of
  Caddy. Those are real, site-specific decisions this generic package cannot make on a customer's
  behalf, named here rather than silently assumed handled.
