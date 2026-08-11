output "name_prefix" {
  description = "Resource name prefix for the selected environment."
  value       = local.name_prefix
}

output "container_image" {
  description = "Container image expected by the Kubernetes deployment."
  value       = var.container_image
}

output "domain_name" {
  description = "Public host configured for webhooks and dashboard access."
  value       = var.domain_name
}

output "production_components" {
  description = "Infrastructure capabilities expected before production launch."
  value       = local.production_components
}

output "aws_app_runtime_secret_name" {
  description = "AWS Secrets Manager secret name used by External Secrets Operator."
  value       = var.enable_aws_secrets_manager ? aws_secretsmanager_secret.app_runtime[0].name : null
}

output "aws_app_runtime_secret_arn" {
  description = "AWS Secrets Manager secret ARN used by External Secrets Operator."
  value       = var.enable_aws_secrets_manager ? aws_secretsmanager_secret.app_runtime[0].arn : null
}

output "aws_external_secrets_read_policy_arn" {
  description = "IAM policy ARN to attach to the External Secrets Operator IRSA role."
  value       = var.enable_aws_secrets_manager ? aws_iam_policy.external_secrets_read[0].arn : null
}

output "aws_external_secrets_irsa_role_arn" {
  description = "IRSA role ARN configured for the bank-voice-agent ServiceAccount."
  value       = var.eks_service_account_role_arn != "" ? var.eks_service_account_role_arn : null
}

output "vpc_id" {
  description = "Application VPC ID."
  value       = var.enable_core_infrastructure ? aws_vpc.main[0].id : null
}

output "private_subnet_ids" {
  description = "Private subnet IDs for workloads and managed services."
  value       = var.enable_core_infrastructure ? aws_subnet.private[*].id : []
}

output "public_subnet_ids" {
  description = "Public subnet IDs for internet-facing load balancers."
  value       = var.enable_core_infrastructure ? aws_subnet.public[*].id : []
}

output "eks_cluster_name" {
  description = "EKS cluster name."
  value       = var.enable_core_infrastructure ? aws_eks_cluster.main[0].name : null
}

output "eks_cluster_endpoint" {
  description = "EKS cluster API endpoint."
  value       = var.enable_core_infrastructure ? aws_eks_cluster.main[0].endpoint : null
}

output "rds_postgres_endpoint" {
  description = "RDS PostgreSQL endpoint."
  value       = var.enable_core_infrastructure ? aws_db_instance.postgres[0].endpoint : null
}

output "redis_primary_endpoint" {
  description = "ElastiCache Redis primary endpoint."
  value       = var.enable_core_infrastructure ? aws_elasticache_replication_group.redis[0].primary_endpoint_address : null
}

output "msk_bootstrap_brokers_tls" {
  description = "MSK TLS bootstrap brokers."
  value       = var.enable_core_infrastructure ? aws_msk_cluster.kafka[0].bootstrap_brokers_tls : null
}

output "acm_certificate_arn" {
  description = "ACM certificate ARN for the application domain."
  value       = var.enable_core_infrastructure && var.enable_acm_certificate ? aws_acm_certificate.app[0].arn : null
}
