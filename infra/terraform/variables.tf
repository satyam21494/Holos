variable "project_name" {
  description = "Logical project name used for tags and resource names."
  type        = string
  default     = "bank-voice-agent"
}

variable "environment" {
  description = "Deployment environment such as dev, staging, or prod."
  type        = string
  default     = "dev"
}

variable "region" {
  description = "Cloud region for environment resources."
  type        = string
  default     = "us-east-1"
}

variable "container_image" {
  description = "Immutable container image reference deployed by the Kubernetes release."
  type        = string
  default     = "ghcr.io/your-org/bank-voice-agent:latest"
}

variable "domain_name" {
  description = "Public domain for the voice-agent API and provider webhooks."
  type        = string
  default     = "holos.co.in"
}

variable "database_name" {
  description = "PostgreSQL database name."
  type        = string
  default     = "voice_agent"
}

variable "enable_core_infrastructure" {
  description = "Create AWS networking, EKS, RDS, Redis, Kafka, DNS/TLS, and observability resources."
  type        = bool
  default     = false
}

variable "availability_zones" {
  description = "Availability zones for subnets. Leave empty to use the first two available zones in the selected region."
  type        = list(string)
  default     = []
}

variable "vpc_cidr" {
  description = "CIDR block for the application VPC."
  type        = string
  default     = "10.40.0.0/16"
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets."
  type        = list(string)
  default     = ["10.40.0.0/20", "10.40.16.0/20"]
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for private subnets."
  type        = list(string)
  default     = ["10.40.128.0/20", "10.40.144.0/20"]
}

variable "enable_nat_gateway" {
  description = "Create NAT gateways for private subnet egress."
  type        = bool
  default     = true
}

variable "eks_cluster_version" {
  description = "EKS Kubernetes version."
  type        = string
  default     = "1.31"
}

variable "eks_node_instance_types" {
  description = "EC2 instance types for the default EKS managed node group."
  type        = list(string)
  default     = ["t3.medium"]
}

variable "eks_node_min_size" {
  description = "Minimum worker nodes in the default EKS node group."
  type        = number
  default     = 2
}

variable "eks_node_desired_size" {
  description = "Desired worker nodes in the default EKS node group."
  type        = number
  default     = 2
}

variable "eks_node_max_size" {
  description = "Maximum worker nodes in the default EKS node group."
  type        = number
  default     = 5
}

variable "db_instance_class" {
  description = "RDS PostgreSQL instance class."
  type        = string
  default     = "db.t4g.medium"
}

variable "db_allocated_storage_gb" {
  description = "Initial RDS PostgreSQL storage in GB."
  type        = number
  default     = 50
}

variable "db_max_allocated_storage_gb" {
  description = "Maximum RDS PostgreSQL autoscaled storage in GB."
  type        = number
  default     = 200
}

variable "db_multi_az" {
  description = "Enable Multi-AZ RDS deployment."
  type        = bool
  default     = true
}

variable "db_backup_retention_days" {
  description = "RDS automated backup retention in days."
  type        = number
  default     = 7
}

variable "redis_node_type" {
  description = "ElastiCache Redis node type."
  type        = string
  default     = "cache.t4g.small"
}

variable "redis_num_cache_clusters" {
  description = "Number of Redis cache clusters in the replication group."
  type        = number
  default     = 2
}

variable "msk_broker_count" {
  description = "Number of MSK broker nodes."
  type        = number
  default     = 2
}

variable "msk_instance_type" {
  description = "MSK broker instance type."
  type        = string
  default     = "kafka.t3.small"
}

variable "msk_ebs_volume_size_gb" {
  description = "MSK broker EBS volume size in GB."
  type        = number
  default     = 100
}

variable "route53_zone_name" {
  description = "Existing Route53 hosted zone name, for example holos.co.in. Leave empty to skip DNS records."
  type        = string
  default     = ""
}

variable "create_route53_records" {
  description = "Create Route53 DNS validation and application alias records."
  type        = bool
  default     = false
}

variable "enable_acm_certificate" {
  description = "Request an ACM certificate for the application domain."
  type        = bool
  default     = true
}

variable "alb_dns_name" {
  description = "AWS Load Balancer DNS name created by the Kubernetes ingress controller. Used for Route53 alias after ingress exists."
  type        = string
  default     = ""
}

variable "alb_zone_id" {
  description = "AWS Load Balancer canonical hosted zone ID. Used for Route53 alias after ingress exists."
  type        = string
  default     = ""
}

variable "enable_aws_secrets_manager" {
  description = "Create AWS Secrets Manager resources for application runtime secrets."
  type        = bool
  default     = true
}

variable "secret_recovery_window_in_days" {
  description = "Recovery window for deleted Secrets Manager secrets."
  type        = number
  default     = 30
}

variable "secret_rotation_days" {
  description = "Documented rotation cadence for managed secrets. Rotation Lambda wiring is intentionally separate."
  type        = number
  default     = 30
}

variable "app_secret_values" {
  description = "Initial application secret values. Supply with a secure tfvars file or CI secret injection; never commit real values."
  type = object({
    database_url                 = string
    database_username            = string
    database_password            = string
    redis_host                   = string
    redis_password               = string
    kafka_bootstrap_servers      = string
    public_base_url              = string
    twilio_auth_token            = string
    exotel_token                 = string
    openai_webhook_secret        = string
    openai_api_key               = string
    service_api_key              = string
    admin_password               = string
    support_password             = string
    operator_password            = string
    auditor_password             = string
    bank_api_bearer_token        = string
    bank_api_api_key             = string
    bank_api_oauth2_secret       = string
    bank_api_key_store_pass      = string
    bank_api_trust_store_pass    = string
    transcript_encryption_key    = string
    transcript_encryption_key_id = string
    recording_encryption_key_id  = string
  })
  sensitive = true
  default = {
    database_url                 = "jdbc:postgresql://replace-me:5432/voice_agent"
    database_username            = "voice_agent"
    database_password            = "replace-me"
    redis_host                   = "replace-me"
    redis_password               = "replace-me"
    kafka_bootstrap_servers      = "replace-me:9092"
    public_base_url              = "https://holos.co.in"
    twilio_auth_token            = "replace-me"
    exotel_token                 = "replace-me"
    openai_webhook_secret        = "replace-me"
    openai_api_key               = "replace-me"
    service_api_key              = "replace-me"
    admin_password               = "{noop}replace-me"
    support_password             = "{noop}replace-me"
    operator_password            = "{noop}replace-me"
    auditor_password             = "{noop}replace-me"
    bank_api_bearer_token        = ""
    bank_api_api_key             = ""
    bank_api_oauth2_secret       = ""
    bank_api_key_store_pass      = ""
    bank_api_trust_store_pass    = ""
    transcript_encryption_key    = ""
    transcript_encryption_key_id = "local-or-unconfigured"
    recording_encryption_key_id  = "aws-kms-required"
  }
}

variable "eks_service_account_role_arn" {
  description = "IAM role ARN used by the bank-voice-agent Kubernetes ServiceAccount through IRSA."
  type        = string
  default     = ""
}
