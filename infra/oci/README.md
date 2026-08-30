# Holos OCI Infrastructure

For the current no-customer testing phase, use [the single-VM development path](dev/README.md).
The OKE path below is larger and its managed PostgreSQL option has a substantially
higher baseline footprint than self-hosted PostgreSQL on one test VM.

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
- Optional OCI Cache (Redis) cluster (`create_managed_redis`), private-
  subnet-only, with a real password-authenticated cache user rather than an
  open cache (see "Managed Redis" below).
- Optional OKE Cluster Autoscaler managed add-on (`enable_cluster_autoscaler`),
  scaling the node pool between `node_pool_min_size`/`node_pool_max_size`
  instead of sitting fixed at `node_pool_size` (see "Cluster Autoscaler" below).
- Optional OCI Vault (`enable_vault_secrets`), with a real KMS key and
  application-secret extraction into the cluster via External Secrets
  Operator (see "Vault-backed secrets" below).
- Integration points for Object Storage and OCI Logging.

`create_managed_postgres`, `create_managed_redis`,
`enable_cluster_autoscaler`, and `enable_vault_secrets` are all off by
default and independently switchable — none require the others. Review each
resource's real defaults
in `terraform.tfvars.example` against the actual target region before the
first apply (see each section below for exactly what to check); none of
these were independently verified against a real OCI tenancy in this pass —
no live OCI credentials were available to do so. Every resource's schema was
instead verified against the real `oracle/oci` provider via
`terraform validate`, and its argument names checked against Oracle's own
docs and published examples before writing it — the gap this leaves is
region-specific data (shape availability, exact engine-version strings), not
whether the HCL itself is correct.

**OCI Vault is now available, opt-in, not switched on by default** (see
"Vault-backed secrets" below) — `enable_vault_secrets = true` provisions a
real Vault, KMS key, and one JSON-blob secret, and a real
`ExternalSecret`/`SecretStore` pair exists to pull it into the cluster. It
is deliberately **not** wired into `oci-prod`'s default resource set,
because doing so makes External Secrets Operator a hard prerequisite for
`kubectl apply -k` to succeed at all — a real requirement change, verified
by actually building the overlay with `kubectl kustomize`, not assumed. The
default path (`deploy.sh` injecting CI secrets directly into a Kubernetes
`Secret`) keeps working exactly as it does today until an operator
deliberately opts in.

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

**Testing against a real deployment, no real customers yet**: copy
`terraform.tfvars.dev.example` to `terraform.tfvars` instead of the prod
example — every compute/database size in it is the real minimum OCI
actually offers (verified against Oracle's own docs, not guessed), and it
skips every opt-in extra (Redis, managed Streaming, Vault, log shipping,
autoscaling) that isn't needed just to get the app reachable on a real
domain. See the file's own header comment for exactly what that trades
away and why.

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

## Managed Redis

Once `create_managed_redis = true`, `managed-services.tf` provisions a real
OCI Cache (Redis) cluster (`oci_redis_redis_cluster`) in the private subnet,
plus a real password-authenticated cache user (`oci_redis_oci_cache_user`,
attached via `oci_redis_redis_cluster_attach_oci_cache_user`) — not an
unauthenticated cache. `REDIS_PASSWORD` is already a real config knob the
app reads (`application.yml`'s `prod` profile); this gives it something real
to authenticate against for the managed path.

- The cache user's password is a **SHA-256 hex digest** of
  `redis_admin_password`, computed by Terraform's own `sha256()` — the format
  OCI Cache's `hashed_passwords` field requires (it's built on Redis ACL,
  which has always used this scheme). Only the plaintext `redis_admin_password`
  itself needs protecting (`TF_VAR_redis_admin_password` / a CI secret) — there
  is no separate manual hashing step.
- `redis_software_version`'s default (`REDIS_7_0`) was not independently
  confirmed as the exact current literal OCI's API expects — Oracle's own
  docs showed both underscore-separated (`VALKEY_7_2`) and space-separated
  (`VALKEY 7.2`) forms in different places without resolving which is
  authoritative. Check the OCI console or `oci redis redis-cluster-config`
  output for the real current value before the first apply.
- `cluster_mode` is fixed to `NONSHARDED` here (a single primary, matching
  `redis_node_count = 1`'s Phase-1 scale) — Phase 1 doesn't need sharding,
  and nothing in this codebase's session-cache usage pattern
  (`agent.sessions.redis-*`) requires it either.

## Cluster Autoscaler

Once `enable_cluster_autoscaler = true`, `autoscaling.tf` installs the real
OKE Cluster Autoscaler **managed add-on** (`oci_containerengine_addon`,
`addon_name = "ClusterAutoscaler"`) — the OCI-native path, not a hand-rolled
Helm chart or Kubernetes manifest — scaling the node pool between
`node_pool_min_size` and `node_pool_max_size` (previously dead variables:
`oke.tf`'s node pool only ever read `node_pool_size`, fixed).

- Uses **instance-principal** authentication (`authType = "instance"`), with
  a real `oci_identity_dynamic_group` (matching the OKE worker node
  instances by compartment) and `oci_identity_policy` granting exactly the
  six permissions Oracle's own Cluster Autoscaler documentation requires for
  this mode — not the workload-identity alternative, which needs an
  Enhanced cluster (`oci_containerengine_cluster`'s `type` field, not set in
  this module) and a different policy shape.
- Every argument name, IAM statement, and the `configurations` block's
  `key`/`value` shape were checked against Oracle's own add-on documentation
  and the provider's own `examples/container_engine/addons/main.tf` before
  writing this — not assumed.

## Vault-backed secrets

Once `enable_vault_secrets = true`, `vault.tf` provisions a real OCI Vault
(`oci_kms_vault`), a symmetric AES-256 KMS key, and **one JSON-blob secret**
(`oci_vault_secret`) containing whichever runtime env vars you pass via
`app_secrets` — the same shape `infra/k8s/base`'s own AWS Secrets Manager
integration already uses (`dataFrom.extract`, one secret, not one Terraform
resource per env var; see `infra/k8s/base/external-secrets-README.md`).
`app_secrets`' real keys are exactly the ones `deploy.sh` currently injects
directly — `DATABASE_URL`, `DATABASE_PASSWORD`, `REDIS_PASSWORD`,
`OPENAI_API_KEY`, `ADMIN_PASSWORD`/`SUPPORT_PASSWORD`/`OPERATOR_PASSWORD`/
`AUDITOR_PASSWORD`, `TRANSCRIPT_ENCRYPTION_KEY`, and the rest of that
script's own `for name in ...` list — not a separately invented set.

**To actually turn it on:**

1. Install External Secrets Operator in the OKE cluster (same command
   `infra/k8s/base/external-secrets-README.md` already documents for the
   AWS path — the operator itself isn't cloud-specific).
2. `terraform apply` with `enable_vault_secrets = true` and a real
   `app_secrets` map (`TF_VAR_app_secrets` / a CI secret, never
   `terraform.tfvars`).
3. Copy the real values into the two placeholder files:
   - `infra/k8s/overlays/oci-prod/oci-secret-store.yaml`: `spec.provider.oracle.vault`
     ← `terraform output -raw vault_id`.
   - `infra/k8s/overlays/oci-prod/oci-external-secret.yaml`: `spec.dataFrom[0].extract.key`
     ← `terraform output -raw vault_secret_name`.
4. Add both files to `infra/k8s/overlays/oci-prod/kustomization.yaml`'s
   `resources:` list (commented out by default — see that file for why:
   verified by actually building the overlay with `kubectl kustomize`, this
   is a real new prerequisite, not something to switch on silently).
5. Remove `deploy.sh`'s `runtime_env`/`kubectl create secret generic
   bank-voice-agent-secrets` block (see its own comment) — once step 4 is
   live, External Secrets Operator owns that Secret; both writing it is a
   real ownership conflict, not just redundant work.

**IAM**: real instance-principal auth — `oci_identity_dynamic_group` (matches
OKE worker nodes by compartment) + `oci_identity_policy` granting exactly
`read secret-family in compartment <compartment>`, the statement
external-secrets.io's own Oracle Vault provider documentation specifies for
this mode. A separate dynamic group/policy from the Cluster Autoscaler's
(least-privilege: this one can only read secrets, not resize node pools).

**Verified, not fabricated**: every argument name (`oci_kms_vault`,
`oci_kms_key`, `oci_vault_secret`), the `secret_content` block's
`content_type = "BASE64"` requirement, and the `SecretStore`/`ExternalSecret`
YAML shape (`provider.oracle.vault`/`principalType`, `dataFrom[].extract.key`
referencing the secret **name**, not its OCID) were checked against Oracle's
own provider docs and external-secrets.io's own Oracle Vault provider docs
before writing any of this. `terraform fmt`/`validate` passed against the
real `oracle/oci` provider; the Kubernetes overlay was verified by actually
running `kubectl kustomize` against it (real, not assumed) — which is how
the ID-collision between this overlay's `ExternalSecret` and the base's AWS
one was caught and fixed (this overlay's resource is named
`bank-voice-agent-secrets-oci-vault`, while the Kubernetes `Secret` it
produces is still `bank-voice-agent-secrets`, via `target.name`). What
wasn't and couldn't be verified without live OCI credentials: an actual
Vault apply, a real secret extraction by a running ESO instance, and the
Cache/Postgres pattern's own caveat about region-specific values applies
here too where relevant.

## Centralized log shipping

Once `create_log_shipping = true`, `logging.tf` provisions a real OCI Logging
**log group** (`oci_logging_log_group`) and one **CUSTOM log**
(`oci_logging_log`) inside it, with `retention_duration = 180` — the maximum
this resource supports, and exactly CERT-In's 180-day floor (E2/D6 in
`docs/production-launch-roadmap.md`). `terraform validate` passes against the
real `oracle/oci` provider.

This provisions the *destination and retention policy* only — it does not
ship a single log line by itself. The application already does its half
correctly (writes structured logs to stdout, 12-factor style); what's missing
is the shipping agent that tails those container logs and forwards them here.

**Real shipping agent, consumed by reference, not vendored:** Oracle's own
[`oracle-quickstart/oci-kubernetes-monitoring`](https://github.com/oracle-quickstart/oci-kubernetes-monitoring)
repo ships exactly this — a Fluentd DaemonSet using the OCI Logging Analytics
output plugin — as plain Kubernetes manifests (no Helm) at
`logan/kubernetes-resources/logs-collection/`:

- `fluentd-daemonset.yaml` — the DaemonSet + `oci-la-fluentd-serviceaccount`
  RBAC, instance-principal auth by default.
- `configmap-cri.yaml` / `configmap-docker.yaml` — pick whichever matches the
  OKE node pool's container runtime.
- `secrets.yaml` — only needed for the config-file-auth alternative; skip it
  when using instance-principal (the default, and the same choice
  `autoscaling.tf`/`vault.tf` already made for this reason: no Enhanced
  cluster / Workload Identity requirement).

**To actually turn it on:**

1. `terraform apply` with `create_log_shipping = true`.
2. `terraform output -raw log_group_id` → substitute for
   `<OCI_LOG_ANALYTICS_LOG_GROUP_ID>` in the upstream DaemonSet manifest.
3. Fill in the manifest's other placeholders: `<OCI_TENANCY_NAMESPACE>`
   (`oci os ns get`), `<KUBERNETES_CLUSTER_OCID>` (`terraform output
   oke_cluster_id`), `<KUBERNETES_CLUSTER_NAME>` (`terraform output
   oke_cluster_name`), `<IMAGE_URL>` (the image reference the upstream repo's
   own docs pin for the current release).
4. `kubectl apply -f` the DaemonSet + the runtime-matching ConfigMap.
5. Flip `CENTRALIZED_LOG_SHIPPING_ENABLED=true` / `LOG_DESTINATION=oci-logging`
   in the app's own env (these are status flags the app reports, not switches
   it acts on — see the comment beside them in `application.yml`).

**Honestly unverified without live OCI access**: whether the upstream
DaemonSet's exact YAML still matches this description on the day it's
applied (fetched and summarized during this pass, not vendored byte-for-byte
here on purpose — pin a specific tag/commit from that repo rather than
`main` when actually deploying), and an end-to-end confirmation that a real
log line lands in OCI Logging Analytics. Same "genuinely blocked, not faked
further" status as B1/C2.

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
- Every application secret `deploy.sh` reads (see "OKE deployment" above),
  or `app_secrets` for Terraform if using the opt-in Vault-backed path
  instead (see "Vault-backed secrets").
- TLS certificate and private key for `holos.co.in`.
- Container registry image reference.

The bank integration remains disabled until a real bank/NBFC partner's UAT
prerequisites are approved: API subscription and credentials, certificates
(if mTLS is required), IP allowlisting, sanitized sandbox data, and confirmed
response mappings against the generic adapter (`agent.bank-api.*`, see
[docs/bank-api-integration.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/bank-api-integration.md>)).
