# Small OCI Development Deployment

Use one Hyderabad VM with 1 OCPU and 4-6 GB RAM, plus a 50 GB boot disk.
Prefer an eligible A1 Flex allocation if available in the tenancy's home region;
verify the console's actual estimate before provisioning. This is not a guarantee
of free capacity. Do not use the existing 1 GB website VM for this stack.

This path uses one application container, PostgreSQL 16, and optional Caddy TLS.
It does not create OKE, a managed database, load balancer, NAT gateway, Kafka,
Redis, or autoscaling. Session state is local to the single app instance;
restarting it interrupts active calls and browser sessions. Database state persists.
The resource caps total approximately 2.2 GB, leaving room for the operating system.

`terraform/` can provision precisely one 1-OCPU/6-GB A1 instance and a network
security group in an existing Hyderabad public subnet. It requires the real
compartment, VCN, subnet, availability domain, compatible Ubuntu image, public
SSH key, and operator /32. Authenticate OCI CLI/Terraform first, run `init` and
`plan`, review the estimate and planned resources, then apply. Keep Terraform
state securely and never run concurrent applies with separate state files.
Existing subnet security lists are additive to NSGs: audit them too; an NSG
cannot restrict a broader SSH rule already present on the subnet. No API keys
or runtime secrets are put in instance metadata or Terraform state by this module.

## Build and Configure

Build on a workstation or CI, not the small VM. Match the VM architecture:

```sh
docker build --platform linux/arm64 -t holos:dev-<git-sha> .
node infra/oci/dev/env.mjs init infra/oci/dev/runtime.env https://dev.holos.co.in --image holos:dev-<git-sha>
```

Node 22+ is required for the configuration helper. It generates independent
encryption keys and strong random account credentials, writes mode 0600, refuses
to overwrite an existing file, and never displays secret values. Built-in dev
account passwords use Spring's `{noop}` prefix; the actual login password is the
value after that prefix. For production use a secret manager and encoded passwords.
Back up this file securely alongside the database: losing the encryption keys
makes encrypted credentials and transcripts unreadable.

To use existing Razorpay credentials, append `--razorpay-from .env`.
Live keys are rejected unless `--allow-live-payments` is explicitly supplied.
Live mode makes real charges; it is not a payment sandbox. The rest of the
telephony, SMS, WhatsApp, banking, and metering integrations stay mocked.

Never upload the root `.env`. Only the selected three Razorpay values are imported
into the generated deployment file. Do not commit or print `runtime.env`.

## Deploy

Install Docker Engine and its Compose v2 plugin from official packages on the VM.
Transfer the image using a private registry or `docker save`/`docker load`, then
transfer this directory and the protected runtime file to `/srv/holos-dev`.
Point the chosen development hostname at the VM. Permit public TCP 80/443;
restrict SSH to the operator IP. Do not expose 5432, 8080, or 8081 in OCI rules.

```sh
cd /srv/holos-dev
bash deploy.sh --edge
```

On a host already running Caddy, omit `--edge` and add a separate hostname to
the existing proxy, forwarding to `127.0.0.1:8080` with `flush_interval -1`.
Block `/actuator` and `/actuator/*` at that proxy. Do not overwrite the public
website's existing configuration. Caddy automatically provisions HTTPS.

Verify `/signin.html`, `/signup.html`, `/checkout-demo.html`, static assets,
an authenticated console page, and the management readiness probe over SSH.
The API should return JSON rather than the static homepage for unknown API paths.
Run `node smoke.mjs runtime.env https://<development-host>` for route, login,
validation, and webhook-signature checks. This sends an ignored synthetic webhook,
not a payment event. Add `--create-order` only when explicitly testing provider
order creation: it creates one INR 1 order, but never submits a payment.

## Payments

Configure the Razorpay account's webhook URL as
`https://<development-host>/webhooks/razorpay`, using the exact secret in
`RAZORPAY_WEBHOOK_SECRET`. Enable the payment/invoice events used by the app.
Verify a signed provider webhook, not merely the checkout browser callback.
The current generic checkout endpoint verifies signatures but does not associate
the standalone order with a tenant invoice; it must not be treated as proof that
a subscription was upgraded. Actual payment submission is a user action.

## Backup and Rollback

`bash backup.sh` creates a verified custom-format PostgreSQL dump and retains
seven days locally. Run it daily using a host scheduler and copy backups to a
separate protected location; local-only backups do not protect against VM loss.
Deployment takes a database backup before replacing a running instance.

For app-only rollback, set `CONTAINER_IMAGE` to the previous version and rerun
deployment. Do not roll an older app across incompatible schema changes. Restore
a dump to a separate empty database first and verify it before switching over.
Never use `docker compose down -v` unless intentionally destroying the test data.

## Migrating to a managed OCI Postgres instance (B1)

This path's `postgres` service (a self-hosted `postgres:16-alpine` container on
the same VM, manually backed up via `backup.sh`) is a deliberate, lighter-weight
alternative to `infra/oci/terraform/managed-services.tf`'s `oci_psql_db_system`
resource -- a real OCI Database with PostgreSQL, with automated daily backups
and point-in-time recovery. Moving from one to the other is a real cutover with
real data, not a config flag flip. In order:

1. **Resolve the Terraform state question first.** `infra/oci/terraform/main.tf`
   defines its own VCN; if the VCN this VM's subnet lives in was hand-built
   rather than applied from this exact Terraform, `terraform apply` will try to
   create a second, colliding one. Either `terraform import` the existing
   VCN/subnets, or set the new `postgres_subnet_id` variable
   (`managed-services.tf`) to target an existing subnet's real OCID directly
   without this module managing the VCN at all -- verify which case applies
   against the actual OCI console before choosing.
2. **Configure a real Terraform backend.** `versions.tf` has a commented,
   filled-in template for an OCI Object Storage S3-compatible backend -- local
   state on one machine is not a safe place to keep state for a real database.
3. **Set the real variables** (`compartment_id`, `postgres_shape`,
   `postgres_admin_password` via `TF_VAR_postgres_admin_password`, backup/PITR
   window overrides if the defaults don't fit) and `create_managed_postgres = true`,
   then `terraform apply`. This provisions a real, billed OCI resource.
4. **Migrate the data**: `./migrate-to-managed-postgres.sh`, run on the VM itself
   (it uses `--network host`, a Linux-only Docker feature) with `DATABASE_URL`/
   `DATABASE_USERNAME`/`DATABASE_PASSWORD` set to the new instance's real
   values from `terraform output`. It dumps the live local database and
   restores into the managed instance, then prints a verification checklist --
   read it; a clean `pg_restore` exit code is not the same as "every row made it."
5. **Cut over**: once verified, set `DATABASE_URL`/`DATABASE_USERNAME`/
   `DATABASE_PASSWORD` in `runtime.env` to the managed instance, then deploy with
   both compose files so the app stops depending on the local container:
   ```sh
   docker compose -f compose.yaml -f compose.managed-postgres.yaml \
     --env-file runtime.env up -d --wait app
   ```
   `compose.managed-postgres.yaml` is an override, not a replacement -- the base
   `compose.yaml` and its `postgres` service definition are untouched either way;
   this only changes what a given `up` invocation actually starts.
6. **Retire the local container** only after production has run against the
   managed instance long enough to trust it, and only once you have a real
   backup of the managed instance's own data (its automated daily backup, not
   the one-time migration dump) -- then `docker compose -f compose.yaml stop postgres`
   and, once confident, remove the `postgres-data` volume.

## Real secrets via OCI Vault (C2)

Today `env.mjs init` writes every credential once, in plaintext, to
`runtime.env` (mode 0600) -- the only copy that ever exists. Rotating one
means editing that file by hand over SSH. `infra/oci/terraform/vault.tf`
(`enable_vault_secrets`) provisions a real OCI Vault holding those same
values as one JSON secret; this path pulls from it instead. This is a
decision, not a requirement -- plaintext-on-disk with a restricted VM is a
real, defensible tradeoff at this scale; do this only if real rotation
without SSH access matters enough to justify it.

1. **Set `secrets_reader_instance_id`** (the new Terraform variable) to this
   VM's real OCID before applying -- leaving it blank grants every instance
   in the compartment read access to the secret, including the unrelated
   website VMs sharing the compartment.
2. **Set `app_secrets`** (`TF_VAR_app_secrets`, a JSON object) to every real
   value currently in `runtime.env`'s secret fields (`DATABASE_PASSWORD`,
   `ADMIN_PASSWORD`, `SUPPORT_PASSWORD`, `OPERATOR_PASSWORD`,
   `AUDITOR_PASSWORD`, `SERVICE_API_KEY`, `TRANSCRIPT_ENCRYPTION_KEY`,
   `PROVIDER_CREDENTIAL_ENCRYPTION_KEY`, `OTP_PEPPER`, and the Razorpay
   values if billing is live) -- not the deployment-topology fields
   (`CONTAINER_IMAGE`, `HOLOS_DOMAIN`, etc.), which stay local to
   `runtime.env` and are never Vault's concern.
3. **Set `enable_vault_secrets = true`** and `terraform apply` -- this is a
   real, billed OCI resource, and (per its own dynamic group/policy) a real
   IAM change in the tenancy. Applying the IAM policy specifically is
   something to run yourself directly, not delegate.
4. **Install the OCI CLI on the VM** if it isn't already, then pull the
   secret in:
   ```sh
   SECRET_OCID=$(terraform output -raw vault_secret_id) # or read it from the console
   ./fetch-secrets-from-vault.sh
   ```
   This merges Vault's values into the existing `runtime.env` (via
   `env.mjs merge`) -- it only touches the keys Vault actually holds, and
   re-validates before writing, same as `init` does.
5. **Restart the app** for the new values to take effect:
   `docker compose --env-file runtime.env -f compose.yaml up -d --wait app`.
6. **Rotating a secret** afterward is: update `app_secrets` in Terraform,
   `apply`, re-run `fetch-secrets-from-vault.sh`, restart the container --
   no manual file editing over SSH.
