# External Secrets On AWS

This Kubernetes base expects production runtime secrets to come from AWS Secrets Manager through External Secrets Operator.

## Required Cluster Add-On

Install External Secrets Operator in the EKS cluster before applying this base:

```bash
helm repo add external-secrets https://charts.external-secrets.io
helm upgrade --install external-secrets external-secrets/external-secrets \
  --namespace external-secrets \
  --create-namespace \
  --set installCRDs=true
```

## Secret Flow

```text
AWS Secrets Manager secret
  bank-voice-agent-prod/app/runtime
        |
        v
ExternalSecret
  bank-voice-agent-secrets
        |
        v
Kubernetes Secret
  bank-voice-agent-secrets
        |
        v
Deployment envFrom secretRef
```

## Required IAM

The `bank-voice-agent` service account uses IRSA:

```yaml
eks.amazonaws.com/role-arn: arn:aws:iam::123456789012:role/bank-voice-agent-external-secrets
```

For AWS production, set `IRSA_ROLE_ARN` in `infra/aws/production.env` and run:

```bash
bash infra/aws/render-production-config.sh
```

Terraform outputs the policy ARN that must be attached to that role:

```bash
terraform -chdir=infra/terraform output aws_external_secrets_read_policy_arn
```

When `eks_service_account_role_arn` is set, Terraform also attaches this policy automatically.

## Values To Replace In Base-Only Deployments

- `external-secret-store.yaml`: replace `us-east-1` if the AWS region differs.
- `external-secret.yaml`: keep the key aligned with Terraform output `aws_app_runtime_secret_name`.
- `service.yaml`: replace the IRSA role annotation with the real role ARN.

## Local Fallback

`secret.example.yaml` is only for local or throwaway clusters. Do not use committed Kubernetes Secret YAML for production.
