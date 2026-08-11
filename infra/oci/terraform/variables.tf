variable "project_name" {
  type    = string
  default = "bank-voice-agent"
}

variable "environment" {
  type    = string
  default = "prod"
}

variable "tenancy_ocid" {
  type      = string
  sensitive = true
}

variable "compartment_id" {
  type = string
}

variable "region" {
  type    = string
  default = "ap-mumbai-1"
}

variable "domain_name" {
  type    = string
  default = "holos.co.in"
}

variable "kubernetes_version" {
  type    = string
  default = "1.31.1"
}

variable "node_image_id" {
  description = "OCI image OCID compatible with the selected OKE Kubernetes version and node architecture."
  type        = string
}

variable "node_shape" {
  type    = string
  default = "VM.Standard.E4.Flex"
}

variable "node_ocpus" {
  type    = number
  default = 2
}

variable "node_memory_in_gbs" {
  type    = number
  default = 16
}

variable "node_pool_min_size" {
  type    = number
  default = 2
}

variable "node_pool_size" {
  type    = number
  default = 2
}

variable "node_pool_max_size" {
  type    = number
  default = 5
}

variable "cluster_endpoint_public" {
  description = "Keep false when CI runs through private OCI connectivity; true is convenient for an initial GitHub-hosted runner."
  type        = bool
  default     = true
}

variable "vcn_cidr" {
  type    = string
  default = "10.40.0.0/16"
}

variable "public_subnet_cidr" {
  type    = string
  default = "10.40.0.0/20"
}

variable "private_subnet_cidr" {
  type    = string
  default = "10.40.128.0/20"
}

variable "create_managed_postgres" {
  type    = bool
  default = false
}

variable "create_managed_redis" {
  type    = bool
  default = false
}

variable "create_managed_streaming" {
  type    = bool
  default = false
}

variable "postgres_host" {
  type    = string
  default = ""
}

variable "postgres_port" {
  type    = number
  default = 5432
}

variable "postgres_database" {
  type    = string
  default = "voice_agent"
}

variable "postgres_username" {
  type    = string
  default = "voice_agent"
}

variable "redis_host" {
  type    = string
  default = ""
}

variable "redis_port" {
  type    = number
  default = 6379
}

variable "kafka_bootstrap_servers" {
  type    = string
  default = ""
}

variable "stream_pool_name" {
  type    = string
  default = "bank-voice-agent-events"
}

variable "streaming_messages_limit_mb" {
  type    = number
  default = 50
}
