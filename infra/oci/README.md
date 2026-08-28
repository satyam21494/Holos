# Holos OCI Infrastructure

This directory is the active production infrastructure path for Holos. It is
separate from the Spring Boot application and provisions the OCI foundation
needed to run the platform on Oracle Kubernetes Engine (OKE).

## Components

- OCI VCN with public and private regional subnets.
- Internet and NAT gateways with separate route tables.
- OKE cluster with private worker nodes.
- OCI Load Balancer for HTTPS and WebSocket traffic.
- Optional OCI Streaming stream pool for Kafka-compatible audit events.
- Optional OCI Database with PostgreSQL system (`create_managed_postgres`),
  private-subnet-only, with a real daily backup policy and point-in-time
  recovery window (see "Managed Postgres backup and recovery" below) — not
  the app's own `docker-compose.yml`/`infra/on-prem` Postgres, which is
  local-dev/self-hosted only.
- Integration points for OCI Cache, OCI Vault, Object Storage, and OCI Logging.

The Redis value is still an external input for now — `create_managed_redis`
exists as a variable but nothing yet provisions OCI Cache from it, the same
gap `create_managed_postgres` had until this pass; that remains open,
separate follow-up work (Track B in `docs/production-launch-roadmap.md` is
Postgres-only). Set `create_managed_postgres` to `true` once the target OCI
shape, private endpoint design, and backup policy defaults in
`terraform.tfvars.example` have been reviewed for the actual target region —
`postgres_shape`'s default in particular should be checked against that
region's real `/shapes` output before applying, shape availability varies by
region and was not independently verified against a real OCI tenancy in this
pass (no live OCI credentials were available to do so; the resource's schema
was verified against the real `oracle/oci` provider via `terraform validate`
instead).

## Prerequisites

Install and authenticate:

- OCI CLI with an API signing key.
- Terraform `1.12+`.
- `kubectl` configured for OKE access.
- A container image published to the selected registry.

Create a copy of the examples and replace all OCIDs and secret values:

```bash
cp infra/oci/production.env.example infra/oci/production.env
cp infra/oci/terraform/terraform.tfvars.example infra/oci/terraform/terraform.tfvars
```

The node image OCID must be compatible with the selected OKE Kubernetes
version and node architecture.

## Terraform

Run from the repository root:

```bash
terraform -chdir=infra/oci/terraform fmt
terraform -chdir=infra/oci/terraform init
terraform -chdir=infra/oci/terraform plan -var-file=terraform.tfvars
terraform -chdir=infra/oci/terraform apply -var-file=terraform.tfvars
```

Before using CI for production, configure the Terraform state in OCI Object
Storage using the S3-compatible backend or another approved remote backend.
Do not use a local runner state for concurrent production changes.

## Managed Postgres backup and recovery

Once `create_managed_postgres = true`, `managed-services.tf` provisions a real
OCI Database with PostgreSQL system (`oci_psql_db_system`) in the private
subnet, with a backup policy configured — not left at whatever OCI defaults
to, and not "the cloud provider backs it up" left unconfigured (the previous
state of this file: `create_managed_postgres` existed as a variable with
nothing that ever consumed it).

**What's actually configured** (`terraform.tfvars.example` defaults, override
per-environment):
- **Daily backups**, starting `02:00` UTC (`postgres_backup_start`).
- **30-day retention** after the db system is deleted (`postgres_backup_retention_days`)
  — matches `infra/on-prem/backup.sh`'s own default retention, so both
  deployment paths carry the same stated policy rather than two different
  numbers with no reason for the difference.
- **7-day point-in-time recovery window** (`postgres_pitr_restore_days`) — a
  restore can target any point in the last 7 days, not just the last daily
  snapshot.

**RPO/RTO, stated plainly, not assumed:**
- **RPO ≈ up to 24 hours** between daily backups for a disaster that needs a
  full restore-from-backup; **RPO ≈ seconds-to-minutes** for anything covered
  by the PITR window instead (i.e. almost everything short of losing the
  backup service itself), since PITR replays the write-ahead log up to the
  requested timestamp rather than only landing on the last snapshot.
- **RTO is not yet measured against a real OCI restore.** Unlike B2 (Flyway
  migrations) and the `infra/on-prem/backup.sh`/`restore.sh` pair, this
  policy was verified for correctness (`terraform validate` against the real
  `oracle/oci` v8.23.0 provider schema — every argument name and nested block
  here is confirmed to match, not guessed) but **not** exercised against a
  live db system, since no OCI tenancy credentials were available in this
  pass. Before relying on this for a real RPO/RTO commitment to a partner,
  actually provision a test db system, trigger a restore (`oci_psql_backup`
  or the PITR path), and time it — the same "verify against the real thing,
  not just the config" discipline this session applied everywhere else it had
  live credentials to do so.
- `postgres_shape`'s default (`PostgreSQL.VM.Standard.E4.Flex.2.32GB`) should
  be checked against the target region's real `/shapes` API output before the
  first apply — shape availability varies by OCI region and this default was
  taken from Oracle's own published example, not confirmed available in
  `ap-mumbai-1` specifically.

## OKE deployment

The deployment script creates the OKE kubeconfig, TLS secret, runtime secret,
and applies the OCI Kubernetes overlay:

```bash
export OCI_CLUSTER_ID="$(terraform -chdir=infra/oci/terraform output -raw oke_cluster_id)"
export OCI_REGION="ap-mumbai-1"
export OCI_CONFIG_FILE="$HOME/.oci/config"
export OCI_KEY_FILE="$HOME/.oci/holos_api_key.pem"
export TLS_CERTIFICATE="$(cat /secure/path/holos.co.in/fullchain.pem)"
export TLS_PRIVATE_KEY="$(cat /secure/path/holos.co.in/privkey.pem)"
export IMAGE="ghcr.io/holos/bank-voice-agent:latest"
bash infra/oci/deploy.sh
```

For real deployment, provide the TLS certificate and private key through a
secret manager or CI secret store. Never commit them to the repository.

The Kubernetes overlay is:

```text
infra/k8s/overlays/oci-prod
```

It removes the legacy AWS External Secrets and NGINX ingress resources, uses
the OCI Load Balancer annotations, and serves `https://holos.co.in`.

## Required OCI values

Configure these through GitHub environment variables and secrets, or through
your approved deployment system:

- OCI tenancy, compartment, region, user OCID, fingerprint, and private key.
- OKE Kubernetes version, node image OCID, shape, and pool size.
- OCI PostgreSQL JDBC URL and credentials.
- OCI Cache host, port, and credentials.
- OCI Streaming bootstrap endpoint and authentication.
- OCI Vault-backed application secrets.
- TLS certificate and private key for `holos.co.in`.
- Container registry image reference.

The bank integration remains disabled until a real bank/NBFC partner's UAT
prerequisites are approved: API subscription and credentials, certificates
(if mTLS is required), IP allowlisting, sanitized sandbox data, and confirmed
response mappings against the generic adapter (`agent.bank-api.*`, see
[docs/bank-api-integration.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/bank-api-integration.md>)).
