# Terraform Skeleton

This folder is intentionally separate from the Spring Boot application. Use it as the control plane for cloud resources, while app code remains under `src/`.

## Current Scope

The checked-in Terraform defines:

- Environment variables.
- Common naming/tagging locals.
- The production component map.
- A recommended module split.
- AWS Secrets Manager resources for application runtime secrets.
- A KMS key for secret encryption.
- A read-only IAM policy for External Secrets Operator.

## Recommended Module Split

Add provider-specific modules when you choose the target cloud:

- `modules/network`: VPC, private subnets, routing, NAT, firewall rules.
- `modules/kubernetes`: EKS, OKE, AKS, GKE, or self-managed cluster hooks.
- `modules/postgres`: managed PostgreSQL, backups, PITR, encryption, parameter groups.
- `modules/redis`: managed Redis with private networking and auth.
- `modules/kafka`: managed Kafka or Redpanda cluster.
- `modules/observability`: metrics, logs, dashboards, alerts.
- `modules/secrets`: additional rotation Lambda wiring and per-service secrets once the platform splits into multiple deployments.

## Commands

```bash
terraform -chdir=infra/terraform fmt
terraform -chdir=infra/terraform init -backend=false
terraform -chdir=infra/terraform validate
terraform -chdir=infra/terraform plan -var-file=terraform.tfvars
```

Before production, configure a remote backend with locking and keep `terraform.tfvars` out of git.

## AWS Secrets Manager

`main.tf` creates one JSON secret named:

```text
<project_name>-<environment>/app/runtime
```

For the production example this is:

```text
bank-voice-agent-prod/app/runtime
```

The Kubernetes `ExternalSecret` reads this key and creates the `bank-voice-agent-secrets` Kubernetes Secret consumed by the deployment.

Set `eks_service_account_role_arn` to the EKS IRSA role used by the `bank-voice-agent` service account. Terraform will attach the generated read-only policy to that role.

See [AWS Secrets Management](</Users/satyamsingh/Documents/AI Voice Agents/docs/aws-secrets-management.md>) for the full runbook.
