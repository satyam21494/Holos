#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
ENV_FILE="${1:-$ROOT_DIR/infra/aws/production.env}"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Missing production env file: $ENV_FILE" >&2
  echo "Copy infra/aws/production.env.example to infra/aws/production.env and replace values." >&2
  exit 1
fi

set -a
source "$ENV_FILE"
set +a

required_vars=(
  PROJECT_NAME ENVIRONMENT AWS_REGION CONTAINER_IMAGE DOMAIN_NAME PUBLIC_BASE_URL BANK_NAME
  ENABLE_CORE_INFRASTRUCTURE AVAILABILITY_ZONES VPC_CIDR PUBLIC_SUBNET_CIDRS PRIVATE_SUBNET_CIDRS ENABLE_NAT_GATEWAY
  EKS_CLUSTER_VERSION EKS_NODE_INSTANCE_TYPES EKS_NODE_MIN_SIZE EKS_NODE_DESIRED_SIZE EKS_NODE_MAX_SIZE
  DB_INSTANCE_CLASS DB_ALLOCATED_STORAGE_GB DB_MAX_ALLOCATED_STORAGE_GB DB_MULTI_AZ DB_BACKUP_RETENTION_DAYS
  REDIS_NODE_TYPE REDIS_NUM_CACHE_CLUSTERS MSK_BROKER_COUNT MSK_INSTANCE_TYPE MSK_EBS_VOLUME_SIZE_GB
  ROUTE53_ZONE_NAME CREATE_ROUTE53_RECORDS ENABLE_ACM_CERTIFICATE ACM_CERTIFICATE_ARN
  CERT_MANAGER_ISSUER_EMAIL AWS_LOAD_BALANCER_SCHEME AWS_LOAD_BALANCER_TARGET_TYPE INGRESS_CLASS_NAME INGRESS_GROUP_NAME
  DATABASE_NAME DATABASE_URL DATABASE_USERNAME DATABASE_PASSWORD
  REDIS_HOST REDIS_PORT REDIS_PASSWORD
  KAFKA_BOOTSTRAP_SERVERS KAFKA_CONSUMER_GROUP_ID OUTBOX_RELAY_TOPIC
  IRSA_ROLE_ARN APP_RUNTIME_SECRET_NAME
  OPENAI_API_KEY OPENAI_WEBHOOK_SECRET TWILIO_AUTH_TOKEN EXOTEL_TOKEN SERVICE_API_KEY
  ADMIN_PASSWORD SUPPORT_PASSWORD OPERATOR_PASSWORD AUDITOR_PASSWORD
  OTEL_TRACING_ENABLED OTEL_SAMPLING_PROBABILITY OTEL_EXPORTER_OTLP_ENDPOINT
  CENTRALIZED_LOG_SHIPPING_ENABLED LOG_DESTINATION CONSENT_PROMPT_REQUIRED CALL_RECORDING_ENABLED
  TRANSCRIPT_RETENTION RECORDING_RETENTION DATA_DELETION_SLA DATA_EXPORT_SLA IMMUTABLE_AUDIT_REQUIRED
  TRANSCRIPT_ENCRYPTION_KEY TRANSCRIPT_ENCRYPTION_KEY_ID RECORDING_ENCRYPTION_KEY_ID
)

for var_name in "${required_vars[@]}"; do
  if [[ -z "${!var_name:-}" ]]; then
    echo "Missing required production value: $var_name" >&2
    exit 1
  fi
done

image_name="${CONTAINER_IMAGE%:*}"
image_tag="${CONTAINER_IMAGE##*:}"
if [[ "$image_name" == "$image_tag" ]]; then
  image_tag="latest"
fi

to_tf_string_list() {
  local raw="$1"
  local output="["
  local first=true
  IFS=',' read -ra values <<< "$raw"
  for value in "${values[@]}"; do
    value="${value#"${value%%[![:space:]]*}"}"
    value="${value%"${value##*[![:space:]]}"}"
    [[ -z "$value" ]] && continue
    if [[ "$first" == true ]]; then
      first=false
    else
      output+=", "
    fi
    output+="\"$value\""
  done
  output+="]"
  printf '%s' "$output"
}

availability_zones_tf="$(to_tf_string_list "$AVAILABILITY_ZONES")"
public_subnet_cidrs_tf="$(to_tf_string_list "$PUBLIC_SUBNET_CIDRS")"
private_subnet_cidrs_tf="$(to_tf_string_list "$PRIVATE_SUBNET_CIDRS")"
eks_node_instance_types_tf="$(to_tf_string_list "$EKS_NODE_INSTANCE_TYPES")"

generated_dir="$ROOT_DIR/infra/k8s/overlays/aws-prod/generated"
mkdir -p "$generated_dir"

cat > "$ROOT_DIR/infra/terraform/terraform.tfvars" <<EOF
project_name    = "$PROJECT_NAME"
environment     = "$ENVIRONMENT"
region          = "$AWS_REGION"
container_image = "$CONTAINER_IMAGE"
domain_name     = "$DOMAIN_NAME"
database_name   = "$DATABASE_NAME"

enable_core_infrastructure = $ENABLE_CORE_INFRASTRUCTURE
availability_zones         = $availability_zones_tf
vpc_cidr                   = "$VPC_CIDR"
public_subnet_cidrs        = $public_subnet_cidrs_tf
private_subnet_cidrs       = $private_subnet_cidrs_tf
enable_nat_gateway         = $ENABLE_NAT_GATEWAY

eks_cluster_version     = "$EKS_CLUSTER_VERSION"
eks_node_instance_types = $eks_node_instance_types_tf
eks_node_min_size       = $EKS_NODE_MIN_SIZE
eks_node_desired_size   = $EKS_NODE_DESIRED_SIZE
eks_node_max_size       = $EKS_NODE_MAX_SIZE

db_instance_class          = "$DB_INSTANCE_CLASS"
db_allocated_storage_gb    = $DB_ALLOCATED_STORAGE_GB
db_max_allocated_storage_gb = $DB_MAX_ALLOCATED_STORAGE_GB
db_multi_az                = $DB_MULTI_AZ
db_backup_retention_days   = $DB_BACKUP_RETENTION_DAYS

redis_node_type          = "$REDIS_NODE_TYPE"
redis_num_cache_clusters = $REDIS_NUM_CACHE_CLUSTERS

msk_broker_count        = $MSK_BROKER_COUNT
msk_instance_type       = "$MSK_INSTANCE_TYPE"
msk_ebs_volume_size_gb  = $MSK_EBS_VOLUME_SIZE_GB

route53_zone_name       = "$ROUTE53_ZONE_NAME"
create_route53_records  = $CREATE_ROUTE53_RECORDS
enable_acm_certificate  = $ENABLE_ACM_CERTIFICATE
alb_dns_name            = "$ALB_DNS_NAME"
alb_zone_id             = "$ALB_ZONE_ID"

enable_aws_secrets_manager    = true
secret_recovery_window_in_days = $SECRET_RECOVERY_WINDOW_DAYS
secret_rotation_days           = $SECRET_ROTATION_DAYS
eks_service_account_role_arn   = "$IRSA_ROLE_ARN"

app_secret_values = {
  database_url              = "$DATABASE_URL"
  database_username         = "$DATABASE_USERNAME"
  database_password         = "$DATABASE_PASSWORD"
  redis_host                = "$REDIS_HOST"
  redis_password            = "$REDIS_PASSWORD"
  kafka_bootstrap_servers   = "$KAFKA_BOOTSTRAP_SERVERS"
  public_base_url           = "$PUBLIC_BASE_URL"
  twilio_auth_token         = "$TWILIO_AUTH_TOKEN"
  exotel_token              = "$EXOTEL_TOKEN"
  openai_webhook_secret     = "$OPENAI_WEBHOOK_SECRET"
  openai_api_key            = "$OPENAI_API_KEY"
  service_api_key           = "$SERVICE_API_KEY"
  admin_password            = "$ADMIN_PASSWORD"
  support_password          = "$SUPPORT_PASSWORD"
  operator_password         = "$OPERATOR_PASSWORD"
  auditor_password          = "$AUDITOR_PASSWORD"
  bank_api_bearer_token     = "$BANK_API_BEARER_TOKEN"
  bank_api_api_key          = "$BANK_API_API_KEY"
  bank_api_oauth2_secret    = "$BANK_API_OAUTH2_CLIENT_SECRET"
  bank_api_key_store_pass   = "$BANK_API_KEY_STORE_PASSWORD"
  bank_api_trust_store_pass = "$BANK_API_TRUST_STORE_PASSWORD"
  transcript_encryption_key = "$TRANSCRIPT_ENCRYPTION_KEY"
  transcript_encryption_key_id = "$TRANSCRIPT_ENCRYPTION_KEY_ID"
  recording_encryption_key_id  = "$RECORDING_ENCRYPTION_KEY_ID"
}
EOF

cat > "$generated_dir/kustomization.yaml" <<EOF
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
resources:
  - ../../../base
  - ../../../addons/cert-manager
  - ../../../addons/prometheus-operator
  - ../../../addons/aws-observability
patches:
  - path: configmap-patch.yaml
  - path: ingress-patch.yaml
  - path: service-account-patch.yaml
  - path: external-secret-patch.yaml
  - path: secret-store-patch.yaml
  - path: certificate-patch.yaml
  - path: cluster-issuer-patch.yaml
  - path: network-policy-patch.yaml
  - path: fluent-bit-cluster-info-patch.yaml
images:
  - name: ghcr.io/your-org/bank-voice-agent
    newName: $image_name
    newTag: "$image_tag"
EOF

cat > "$generated_dir/configmap-patch.yaml" <<EOF
apiVersion: v1
kind: ConfigMap
metadata:
  name: bank-voice-agent-config
  namespace: bank-voice-agent
data:
  APP_ENV: "$ENVIRONMENT"
  BANK_NAME: "$BANK_NAME"
  REALTIME_PROVIDER: "$REALTIME_PROVIDER"
  OPENAI_REALTIME_MODEL: "$OPENAI_REALTIME_MODEL"
  REDIS_PORT: "$REDIS_PORT"
  KAFKA_CONSUMER_GROUP_ID: "$KAFKA_CONSUMER_GROUP_ID"
  OUTBOX_RELAY_TOPIC: "$OUTBOX_RELAY_TOPIC"
  OUTBOX_RELAY_BATCH_SIZE: "$OUTBOX_RELAY_BATCH_SIZE"
  OUTBOX_RELAY_FIXED_DELAY: "$OUTBOX_RELAY_FIXED_DELAY"
  OUTBOX_RELAY_PUBLISH_TIMEOUT: "$OUTBOX_RELAY_PUBLISH_TIMEOUT"
  OUTBOX_RELAY_MAX_ATTEMPTS: "$OUTBOX_RELAY_MAX_ATTEMPTS"
  SESSION_REDIS_TTL: "$SESSION_REDIS_TTL"
  OTEL_TRACING_ENABLED: "$OTEL_TRACING_ENABLED"
  OTEL_SAMPLING_PROBABILITY: "$OTEL_SAMPLING_PROBABILITY"
  OTEL_EXPORTER_OTLP_ENDPOINT: "$OTEL_EXPORTER_OTLP_ENDPOINT"
  CENTRALIZED_LOG_SHIPPING_ENABLED: "$CENTRALIZED_LOG_SHIPPING_ENABLED"
  LOG_DESTINATION: "$LOG_DESTINATION"
  CONSENT_PROMPT_REQUIRED: "$CONSENT_PROMPT_REQUIRED"
  CALL_RECORDING_ENABLED: "$CALL_RECORDING_ENABLED"
  TRANSCRIPT_RETENTION: "$TRANSCRIPT_RETENTION"
  RECORDING_RETENTION: "$RECORDING_RETENTION"
  DATA_DELETION_SLA: "$DATA_DELETION_SLA"
  DATA_EXPORT_SLA: "$DATA_EXPORT_SLA"
  IMMUTABLE_AUDIT_REQUIRED: "$IMMUTABLE_AUDIT_REQUIRED"
  CORS_ALLOWED_ORIGINS: "$CORS_ALLOWED_ORIGINS"
EOF

cat > "$generated_dir/ingress-patch.yaml" <<EOF
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: bank-voice-agent
  namespace: bank-voice-agent
  annotations:
    alb.ingress.kubernetes.io/scheme: "$AWS_LOAD_BALANCER_SCHEME"
    alb.ingress.kubernetes.io/target-type: "$AWS_LOAD_BALANCER_TARGET_TYPE"
    alb.ingress.kubernetes.io/group.name: "$INGRESS_GROUP_NAME"
    alb.ingress.kubernetes.io/certificate-arn: "$ACM_CERTIFICATE_ARN"
    alb.ingress.kubernetes.io/listen-ports: '[{"HTTPS":443}]'
    alb.ingress.kubernetes.io/ssl-redirect: "443"
spec:
  ingressClassName: "$INGRESS_CLASS_NAME"
  rules:
    - host: "$DOMAIN_NAME"
      http:
        paths:
          - path: /
            pathType: Prefix
            backend:
              service:
                name: bank-voice-agent
                port:
                  name: http
  tls:
    - hosts:
        - "$DOMAIN_NAME"
      secretName: bank-voice-agent-tls
EOF

cat > "$generated_dir/certificate-patch.yaml" <<EOF
apiVersion: cert-manager.io/v1
kind: Certificate
metadata:
  name: bank-voice-agent
  namespace: bank-voice-agent
spec:
  secretName: bank-voice-agent-tls
  dnsNames:
    - "$DOMAIN_NAME"
EOF

cat > "$generated_dir/cluster-issuer-patch.yaml" <<EOF
apiVersion: cert-manager.io/v1
kind: ClusterIssuer
metadata:
  name: letsencrypt-production
spec:
  acme:
    email: "$CERT_MANAGER_ISSUER_EMAIL"
    server: https://acme-v02.api.letsencrypt.org/directory
    privateKeySecretRef:
      name: letsencrypt-production-account-key
    solvers:
      - http01:
          ingress:
            class: "$INGRESS_CLASS_NAME"
EOF

cat > "$generated_dir/service-account-patch.yaml" <<EOF
apiVersion: v1
kind: ServiceAccount
metadata:
  name: bank-voice-agent
  namespace: bank-voice-agent
  annotations:
    eks.amazonaws.com/role-arn: "$IRSA_ROLE_ARN"
EOF

cat > "$generated_dir/external-secret-patch.yaml" <<EOF
apiVersion: external-secrets.io/v1beta1
kind: ExternalSecret
metadata:
  name: bank-voice-agent-secrets
  namespace: bank-voice-agent
spec:
  dataFrom:
    - extract:
        key: "$APP_RUNTIME_SECRET_NAME"
EOF

cat > "$generated_dir/secret-store-patch.yaml" <<EOF
apiVersion: external-secrets.io/v1beta1
kind: SecretStore
metadata:
  name: aws-secrets-manager
  namespace: bank-voice-agent
spec:
  provider:
    aws:
      service: SecretsManager
      region: "$AWS_REGION"
      auth:
        jwt:
          serviceAccountRef:
            name: bank-voice-agent
EOF

cat > "$generated_dir/network-policy-patch.yaml" <<EOF
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: bank-voice-agent-default
  namespace: bank-voice-agent
spec:
  ingress:
    - from:
        - namespaceSelector:
            matchLabels:
              kubernetes.io/metadata.name: kube-system
        - namespaceSelector:
            matchLabels:
              kubernetes.io/metadata.name: ingress-nginx
        - namespaceSelector:
            matchLabels:
              kubernetes.io/metadata.name: amazon-cloudwatch
        - namespaceSelector:
            matchLabels:
              kubernetes.io/metadata.name: monitoring
      ports:
        - protocol: TCP
          port: 8080
  egress:
    - to:
        - namespaceSelector:
            matchLabels:
              kubernetes.io/metadata.name: kube-system
      ports:
        - protocol: UDP
          port: 53
        - protocol: TCP
          port: 53
    - to:
        - ipBlock:
            cidr: "$VPC_CIDR"
      ports:
        - protocol: TCP
          port: 5432
        - protocol: TCP
          port: 6379
        - protocol: TCP
          port: 9092
        - protocol: TCP
          port: 9094
    - to:
        - ipBlock:
            cidr: 0.0.0.0/0
      ports:
        - protocol: TCP
          port: 443
EOF

cat > "$generated_dir/fluent-bit-cluster-info-patch.yaml" <<EOF
apiVersion: v1
kind: ConfigMap
metadata:
  name: fluent-bit-cluster-info
  namespace: amazon-cloudwatch
data:
  cluster.name: "$PROJECT_NAME-$ENVIRONMENT"
  logs.region: "$AWS_REGION"
EOF

terraform -chdir="$ROOT_DIR/infra/terraform" fmt -write=true terraform.tfvars >/dev/null

echo "Generated:"
echo "  infra/terraform/terraform.tfvars"
echo "  infra/k8s/overlays/aws-prod/generated/kustomization.yaml"
echo
echo "Next:"
echo "  terraform -chdir=infra/terraform plan -var-file=terraform.tfvars"
echo "  kubectl apply -k infra/k8s/overlays/aws-prod/generated"
