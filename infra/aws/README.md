# Legacy AWS Production Environment

AWS is no longer the active deployment target. Use [OCI Production Environment](../oci/README.md) for Holos production. The files in this directory are retained only as a migration reference.

Production values are centralized in one file:

```bash
cp infra/aws/production.env.example infra/aws/production.env
```

Replace values in `infra/aws/production.env`, then render production config:

```bash
bash infra/aws/render-production-config.sh
```

The renderer generates:

```text
infra/terraform/terraform.tfvars
infra/k8s/overlays/aws-prod/generated/kustomization.yaml
infra/k8s/overlays/aws-prod/generated/*.yaml
```

Both outputs are ignored by git because they contain deployment-specific values.

## Values You Replace

- `CONTAINER_IMAGE`: pushed production image.
- `DOMAIN_NAME`: public host for the app and webhooks.
- `PUBLIC_BASE_URL`: external HTTPS base URL.
- Terraform state values: `TF_STATE_BUCKET`, `TF_LOCK_TABLE` for GitHub Actions remote state.
- AWS network values: `VPC_CIDR`, `PUBLIC_SUBNET_CIDRS`, `PRIVATE_SUBNET_CIDRS`, `AVAILABILITY_ZONES`.
- EKS values: `EKS_CLUSTER_VERSION`, `EKS_NODE_INSTANCE_TYPES`, `EKS_NODE_MIN_SIZE`, `EKS_NODE_DESIRED_SIZE`, `EKS_NODE_MAX_SIZE`.
- RDS values: `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `DB_INSTANCE_CLASS`, storage, backup, and Multi-AZ settings.
- Redis values: `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `REDIS_NODE_TYPE`, cluster count.
- Kafka values: `KAFKA_BOOTSTRAP_SERVERS`, `MSK_BROKER_COUNT`, `MSK_INSTANCE_TYPE`, broker storage.
- DNS/TLS values: `ROUTE53_ZONE_NAME`, `CREATE_ROUTE53_RECORDS`, `ACM_CERTIFICATE_ARN`, `CERT_MANAGER_ISSUER_EMAIL`, ALB settings.
- `IRSA_ROLE_ARN`: EKS service account role for External Secrets Operator access.
- `APP_RUNTIME_SECRET_NAME`: AWS Secrets Manager secret name.
- Provider secrets: Twilio, Exotel, OpenAI, bank API credentials.
- Admin/support/operator/auditor passwords.

## Terraform Scope

`infra/terraform` now defines AWS production resources behind `ENABLE_CORE_INFRASTRUCTURE`:

- VPC, public/private subnets, NAT, route tables, and private security group.
- EKS cluster and managed node group.
- RDS PostgreSQL with encryption, backups, Multi-AZ option, and deletion protection.
- ElastiCache Redis with transit encryption, at-rest encryption, and auth token.
- MSK Kafka with TLS and CloudWatch broker logs.
- ACM certificate and optional Route53 validation/application records.
- CloudWatch log groups and baseline alarms.
- AWS Secrets Manager runtime secret and read policy for External Secrets Operator.

## Deploy Flow

```bash
terraform -chdir=infra/terraform init
terraform -chdir=infra/terraform plan -var-file=terraform.tfvars
terraform -chdir=infra/terraform apply -var-file=terraform.tfvars

kubectl apply -k infra/k8s/overlays/aws-prod/generated
```

Do not edit generated Kubernetes YAML directly. Change `infra/aws/production.env` and rerender.

## GitHub Deployment Flow

`.github/workflows/deploy.yml` expects GitHub environment variables and secrets matching `infra/aws/production.env.example`.

Required GitHub secret:

- `AWS_DEPLOY_ROLE_ARN`: AWS IAM role assumed by GitHub Actions through OIDC.

Required GitHub environment variables for Terraform state:

- `TF_STATE_BUCKET`
- `TF_LOCK_TABLE`

Other sensitive values should be GitHub environment secrets:

- `DATABASE_PASSWORD`
- `REDIS_PASSWORD`
- `OPENAI_API_KEY`
- `OPENAI_WEBHOOK_SECRET`
- `TWILIO_AUTH_TOKEN`
- `EXOTEL_TOKEN`
- `SERVICE_API_KEY`
- `ADMIN_PASSWORD`, `SUPPORT_PASSWORD`, `OPERATOR_PASSWORD`, `AUDITOR_PASSWORD`
- Bank API secret values

Use GitHub Environments named `staging` and `prod` to add manual approval gates before deployment.
