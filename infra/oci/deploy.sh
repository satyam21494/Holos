#!/usr/bin/env bash
set -euo pipefail

: "${OCI_CLUSTER_ID:?OCI_CLUSTER_ID is required}"
: "${OCI_REGION:?OCI_REGION is required}"
: "${OCI_CONFIG_FILE:?OCI_CONFIG_FILE is required}"
: "${OCI_KEY_FILE:?OCI_KEY_FILE is required}"
: "${TLS_CERTIFICATE:?TLS_CERTIFICATE is required}"
: "${TLS_PRIVATE_KEY:?TLS_PRIVATE_KEY is required}"
: "${IMAGE:?IMAGE is required}"

runtime_dir="${RUNNER_TEMP:-/tmp}/holos-oci"
umask 077
mkdir -p "$runtime_dir"
trap 'rm -f "$runtime_dir/runtime.env" "$runtime_dir/tls.key" "$runtime_dir/tls.crt" "$runtime_dir/kubeconfig"' EXIT

oci --config-file "$OCI_CONFIG_FILE" ce cluster create-kubeconfig \
  --cluster-id "$OCI_CLUSTER_ID" \
  --file "$runtime_dir/kubeconfig" \
  --region "$OCI_REGION" \
  --token-version 2.0.0 \
  --kube-endpoint PUBLIC_ENDPOINT
chmod 600 "$runtime_dir/kubeconfig"
export KUBECONFIG="$runtime_dir/kubeconfig"

kubectl create namespace bank-voice-agent --dry-run=client -o yaml | kubectl apply -f -

printf '%s' "$TLS_CERTIFICATE" > "$runtime_dir/tls.crt"
printf '%s' "$TLS_PRIVATE_KEY" > "$runtime_dir/tls.key"
kubectl -n bank-voice-agent create secret tls bank-voice-agent-tls \
  --cert="$runtime_dir/tls.crt" \
  --key="$runtime_dir/tls.key" \
  --dry-run=client -o yaml | kubectl apply -f -

# Once infra/oci/terraform's enable_vault_secrets = true is applied and
# infra/k8s/overlays/oci-prod's ExternalSecret is wired in (see infra/oci/README.md's
# "Vault-backed secrets" section), External Secrets Operator owns bank-voice-agent-secrets
# instead -- this block becomes redundant and should be removed, not left running alongside it;
# both writing the same Secret name is a real ownership conflict, not just duplicate work.
runtime_env="$runtime_dir/runtime.env"
: > "$runtime_env"
export BILLING_PROVIDER="${BILLING_PROVIDER:-mock}"
export BANK_API_PROVIDER="${BANK_API_PROVIDER:-mock}"
for name in \
  DATABASE_URL DATABASE_USERNAME DATABASE_PASSWORD REDIS_HOST REDIS_PORT REDIS_PASSWORD \
  KAFKA_BOOTSTRAP_SERVERS PUBLIC_BASE_URL CORS_ALLOWED_ORIGINS OPENAI_API_KEY OPENAI_WEBHOOK_SECRET \
  TWILIO_ACCOUNT_SID TWILIO_AUTH_TOKEN TWILIO_FROM_NUMBER EXOTEL_TOKEN SERVICE_API_KEY \
  ADMIN_PASSWORD SUPPORT_PASSWORD OPERATOR_PASSWORD AUDITOR_PASSWORD \
  BANK_API_PROVIDER BANK_API_BASE_URL BANK_API_AUTH_TYPE BANK_API_BEARER_TOKEN BANK_API_API_KEY \
  BANK_API_OAUTH2_TOKEN_URL BANK_API_OAUTH2_CLIENT_ID BANK_API_OAUTH2_CLIENT_SECRET \
  BANK_API_KEY_STORE_PASSWORD BANK_API_TRUST_STORE_PASSWORD TRANSCRIPT_ENCRYPTION_KEY \
  PROVIDER_CREDENTIAL_ENCRYPTION_KEY OTP_PEPPER \
  BILLING_PROVIDER RAZORPAY_KEY_ID RAZORPAY_KEY_SECRET RAZORPAY_WEBHOOK_SECRET; do
  printf '%s=%s\n' "$name" "${!name:-}" >> "$runtime_env"
done

kubectl -n bank-voice-agent create secret generic bank-voice-agent-secrets \
  --from-env-file="$runtime_env" \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -k "$PWD/infra/k8s/overlays/oci-prod"
kubectl -n bank-voice-agent set image deployment/bank-voice-agent app="$IMAGE"
kubectl -n bank-voice-agent rollout status deployment/bank-voice-agent --timeout=10m
