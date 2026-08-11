# Legacy AWS Secrets Management

This document is retained for historical reference only. The active production target is OCI; see [OCI Production Environment](</Users/satyamsingh/Documents/AI Voice Agents/infra/oci/README.md>).

The previous AWS deployment stored runtime secrets in AWS Secrets Manager and synced them into EKS through External Secrets Operator.

## What Terraform Creates

Terraform under `infra/terraform` creates:

- A KMS key with automatic key rotation enabled.
- A KMS alias named `alias/<project>-<environment>-secrets`.
- One JSON Secrets Manager secret named `<project>-<environment>/app/runtime`.
- An initial secret version from `app_secret_values`.
- A read-only IAM policy for External Secrets Operator.
- Optional IAM policy attachment when `eks_service_account_role_arn` is provided.

The application secret contains environment variable names consumed by the Spring Boot deployment:

```text
DATABASE_URL
DATABASE_USERNAME
DATABASE_PASSWORD
REDIS_HOST
REDIS_PASSWORD
KAFKA_BOOTSTRAP_SERVERS
PUBLIC_BASE_URL
TWILIO_AUTH_TOKEN
EXOTEL_TOKEN
OPENAI_WEBHOOK_SECRET
OPENAI_API_KEY
SERVICE_API_KEY
ADMIN_PASSWORD
SUPPORT_PASSWORD
OPERATOR_PASSWORD
AUDITOR_PASSWORD
BANK_API_BEARER_TOKEN
BANK_API_API_KEY
BANK_API_OAUTH2_CLIENT_SECRET
BANK_API_KEY_STORE_PASSWORD
BANK_API_TRUST_STORE_PASSWORD
```

## Provisioning

Use a private `terraform.tfvars` file. Do not commit real values.

```bash
bash infra/aws/render-production-config.sh
terraform -chdir=infra/terraform init
terraform -chdir=infra/terraform plan -var-file=terraform.tfvars
terraform -chdir=infra/terraform apply -var-file=terraform.tfvars
```

After apply, check the secret name:

```bash
terraform -chdir=infra/terraform output aws_app_runtime_secret_name
```

The Kubernetes `ExternalSecret` key must match this output.

## EKS Integration

Install External Secrets Operator:

```bash
helm repo add external-secrets https://charts.external-secrets.io
helm upgrade --install external-secrets external-secrets/external-secrets \
  --namespace external-secrets \
  --create-namespace \
  --set installCRDs=true
```

Configure IRSA for the `bank-voice-agent` service account and attach the Terraform-created read policy:

```bash
terraform -chdir=infra/terraform output aws_external_secrets_read_policy_arn
```

Then replace the placeholder service account annotation in:

```text
infra/k8s/base/service.yaml
```

Apply the Kubernetes base:

```bash
kubectl apply -k infra/k8s/base
```

Verify sync:

```bash
kubectl -n bank-voice-agent get externalsecret bank-voice-agent-secrets
kubectl -n bank-voice-agent get secret bank-voice-agent-secrets
```

## Rotation Strategy

Use this rotation policy:

- Rotate application API keys every 30 days.
- Rotate admin/support/operator/auditor passwords immediately after staff changes and at least every 30 days.
- Rotate provider webhook secrets when provider console access changes.
- Rotate database and Redis credentials through managed AWS service rotation where supported.
- Rotate bank API credentials under the bank integration owner's change window.
- Rotate MSK/SASL credentials according to the bank's platform policy if IAM auth is not used.

For secrets manually updated in AWS Secrets Manager, External Secrets Operator refreshes Kubernetes values every hour. Restart the deployment after rotation if the app needs process-level environment variables to reload:

```bash
kubectl -n bank-voice-agent rollout restart deployment/bank-voice-agent
```

## Production Controls

- Enable CloudTrail data events or management events sufficient to audit secret reads and changes.
- Restrict secret read access to the EKS IRSA role only.
- Keep Terraform state in an encrypted remote backend with locking.
- Do not store real `terraform.tfvars` values in git or CI logs.
- Use customer-managed KMS keys for regulated environments.
- Alert on secret deletion, policy changes, failed reads, and unexpected principals reading the secret.
