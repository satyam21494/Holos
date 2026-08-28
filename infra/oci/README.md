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
- Integration points for OCI PostgreSQL, OCI Cache, OCI Vault, Object Storage,
  and OCI Logging.

The PostgreSQL and Redis values are intentionally external inputs for now. Set
`create_managed_postgres` and `create_managed_redis` only after the target OCI
shapes, private endpoints, backups, and network security policies are approved.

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
