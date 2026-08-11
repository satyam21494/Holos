locals {
  name_prefix = "${var.project_name}-${var.environment}"

  common_tags = {
    Project     = var.project_name
    Environment = var.environment
    ManagedBy   = "terraform"
  }

  production_components = {
    network           = "VPC/private subnets/NAT or cloud equivalent"
    compute           = "Managed Kubernetes cluster"
    database          = "Managed PostgreSQL with backups and encryption"
    cache             = "Managed Redis with auth and TLS"
    messaging         = "Managed Kafka or Redpanda with private networking"
    ingress           = "TLS ingress or load balancer for telephony webhooks"
    secrets           = "Cloud secrets manager and Kubernetes external secret sync"
    observability     = "Prometheus-compatible metrics and centralized logs"
    disaster_recovery = "Database PITR, multi-AZ nodes, restore runbook"
  }

  app_secret_name = "${local.name_prefix}/app/runtime"

  app_database_url            = var.enable_core_infrastructure ? "jdbc:postgresql://${aws_db_instance.postgres[0].address}:5432/${var.database_name}" : var.app_secret_values.database_url
  app_redis_host              = var.enable_core_infrastructure ? aws_elasticache_replication_group.redis[0].primary_endpoint_address : var.app_secret_values.redis_host
  app_kafka_bootstrap_servers = var.enable_core_infrastructure ? aws_msk_cluster.kafka[0].bootstrap_brokers_tls : var.app_secret_values.kafka_bootstrap_servers

  app_secret_payload = {
    DATABASE_URL                  = local.app_database_url
    DATABASE_USERNAME             = var.app_secret_values.database_username
    DATABASE_PASSWORD             = var.app_secret_values.database_password
    REDIS_HOST                    = local.app_redis_host
    REDIS_PASSWORD                = var.app_secret_values.redis_password
    KAFKA_BOOTSTRAP_SERVERS       = local.app_kafka_bootstrap_servers
    PUBLIC_BASE_URL               = var.app_secret_values.public_base_url
    TWILIO_AUTH_TOKEN             = var.app_secret_values.twilio_auth_token
    EXOTEL_TOKEN                  = var.app_secret_values.exotel_token
    OPENAI_WEBHOOK_SECRET         = var.app_secret_values.openai_webhook_secret
    OPENAI_API_KEY                = var.app_secret_values.openai_api_key
    SERVICE_API_KEY               = var.app_secret_values.service_api_key
    ADMIN_PASSWORD                = var.app_secret_values.admin_password
    SUPPORT_PASSWORD              = var.app_secret_values.support_password
    OPERATOR_PASSWORD             = var.app_secret_values.operator_password
    AUDITOR_PASSWORD              = var.app_secret_values.auditor_password
    BANK_API_BEARER_TOKEN         = var.app_secret_values.bank_api_bearer_token
    BANK_API_API_KEY              = var.app_secret_values.bank_api_api_key
    BANK_API_OAUTH2_CLIENT_SECRET = var.app_secret_values.bank_api_oauth2_secret
    BANK_API_KEY_STORE_PASSWORD   = var.app_secret_values.bank_api_key_store_pass
    BANK_API_TRUST_STORE_PASSWORD = var.app_secret_values.bank_api_trust_store_pass
    TRANSCRIPT_ENCRYPTION_KEY     = var.app_secret_values.transcript_encryption_key
    TRANSCRIPT_ENCRYPTION_KEY_ID  = var.app_secret_values.transcript_encryption_key_id
    RECORDING_ENCRYPTION_KEY_ID   = var.app_secret_values.recording_encryption_key_id
  }

  selected_azs = length(var.availability_zones) > 0 ? var.availability_zones : slice(data.aws_availability_zones.available.names, 0, 2)
}

provider "aws" {
  region = var.region
}

resource "aws_kms_key" "secrets" {
  count                   = var.enable_aws_secrets_manager ? 1 : 0
  description             = "KMS key for ${local.name_prefix} application secrets"
  deletion_window_in_days = 30
  enable_key_rotation     = true

  tags = local.common_tags
}

resource "aws_kms_alias" "secrets" {
  count         = var.enable_aws_secrets_manager ? 1 : 0
  name          = "alias/${local.name_prefix}-secrets"
  target_key_id = aws_kms_key.secrets[0].key_id
}

resource "aws_secretsmanager_secret" "app_runtime" {
  count                   = var.enable_aws_secrets_manager ? 1 : 0
  name                    = local.app_secret_name
  description             = "Runtime secrets for the ${local.name_prefix} application"
  kms_key_id              = aws_kms_key.secrets[0].arn
  recovery_window_in_days = var.secret_recovery_window_in_days

  tags = merge(local.common_tags, {
    RotationCadenceDays = tostring(var.secret_rotation_days)
    SecretSchema        = "bank-voice-agent-runtime-v1"
  })
}

resource "aws_secretsmanager_secret_version" "app_runtime" {
  count         = var.enable_aws_secrets_manager ? 1 : 0
  secret_id     = aws_secretsmanager_secret.app_runtime[0].id
  secret_string = jsonencode(local.app_secret_payload)

  lifecycle {
    ignore_changes = [secret_string]
  }
}

data "aws_iam_policy_document" "external_secrets_read" {
  count = var.enable_aws_secrets_manager ? 1 : 0

  statement {
    sid = "ReadBankVoiceAgentRuntimeSecret"
    actions = [
      "secretsmanager:GetSecretValue",
      "secretsmanager:DescribeSecret"
    ]
    resources = [
      aws_secretsmanager_secret.app_runtime[0].arn
    ]
  }

  statement {
    sid = "DecryptBankVoiceAgentRuntimeSecret"
    actions = [
      "kms:Decrypt"
    ]
    resources = [
      aws_kms_key.secrets[0].arn
    ]
  }
}

resource "aws_iam_policy" "external_secrets_read" {
  count       = var.enable_aws_secrets_manager ? 1 : 0
  name        = "${local.name_prefix}-external-secrets-read"
  description = "Allows External Secrets Operator to read ${local.name_prefix} runtime secrets"
  policy      = data.aws_iam_policy_document.external_secrets_read[0].json

  tags = local.common_tags
}

resource "aws_iam_role_policy_attachment" "external_secrets_read" {
  count      = var.enable_aws_secrets_manager && var.eks_service_account_role_arn != "" ? 1 : 0
  role       = element(split("/", var.eks_service_account_role_arn), length(split("/", var.eks_service_account_role_arn)) - 1)
  policy_arn = aws_iam_policy.external_secrets_read[0].arn
}
