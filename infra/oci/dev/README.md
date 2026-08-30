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
