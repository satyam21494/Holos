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
  description = "OCI image OCID compatible with the selected OKE Kubernetes version and node architecture. Leave blank (the default) to auto-discover the newest compatible non-ARM Oracle Linux image via oci_containerengine_node_pool_option -- see oke.tf's local.resolved_node_image_id. Only set this explicitly to pin a specific image."
  type        = string
  default     = ""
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

variable "enable_cluster_autoscaler" {
  description = "Installs the OKE Cluster Autoscaler managed add-on (autoscaling.tf), scaling the node pool between node_pool_min_size and node_pool_max_size instead of sitting fixed at node_pool_size. Off by default, matching the create_managed_* opt-in pattern."
  type        = bool
  default     = false
}

variable "enable_vault_secrets" {
  description = "Provisions a real OCI Vault + KMS key + one JSON-blob secret (vault.tf) that infra/k8s/overlays/oci-prod's ExternalSecret extracts into the runtime Kubernetes Secret, replacing infra/oci/deploy.sh's current CI-env-vars-straight-into-a-plain-Secret path (C2 in docs/production-launch-roadmap.md). Off by default, matching the create_managed_* opt-in pattern."
  type        = bool
  default     = false
}

variable "create_log_shipping" {
  description = "Provisions a real OCI Logging log group + a 180-day-retention CUSTOM log (logging.tf) for centralized application log shipping (E2/D6 in docs/production-launch-roadmap.md). Off by default, matching the create_managed_*/enable_vault_secrets opt-in pattern."
  type        = bool
  default     = false
}

variable "app_secrets" {
  description = "Every runtime env var the app needs at the value infra/oci/deploy.sh currently injects directly (DATABASE_PASSWORD, REDIS_PASSWORD, OPENAI_API_KEY, ADMIN_PASSWORD, etc.) -- stored as one JSON blob in OCI Vault when enable_vault_secrets = true, the same shape infra/k8s/base's AWS Secrets Manager secret already uses. Pass via TF_VAR_app_secrets (a JSON object) or a CI secret, never committed to terraform.tfvars."
  type        = map(string)
  sensitive   = true
  default     = {}
}

variable "secrets_reader_instance_id" {
  description = "C2 (docs/production-launch-roadmap.md): when set, oci_identity_dynamic_group.secrets_reader (vault.tf) matches exactly this Compute instance's real OCID instead of every instance in the whole compartment. Set this for the Compose-based deployment path (infra/oci/dev/fetch-secrets-from-vault.sh, one specific VM) -- leave blank (the default, matching the original behavior) for the OKE worker-node-pool path this variable didn't originally distinguish from."
  type        = string
  default     = ""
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

# The variables below configure the oci_psql_db_system resource itself (managed-services.tf),
# consumed only when create_managed_postgres = true.

variable "postgres_db_version" {
  description = "Must be a version OCI Database with PostgreSQL actually supports -- 14, 15, or 16 as of this writing."
  type        = string
  default     = "16"
}

variable "postgres_shape" {
  # Was "PostgreSQL.VM.Standard.E4.Flex.2.32GB" -- verified against Oracle's own current Supported
  # Shapes page (docs.oracle.com/en-us/iaas/Content/postgresql/supported-shapes.htm) and that shape
  # does not exist; OCI Database with PostgreSQL only offers E5 and Standard3 flex families (no
  # E4), a real bug this fixes rather than assumed correct from an earlier pass. Defaulting to the
  # true flexible shape (not one of its fixed 2.32GB/4.64GB/... presets) so
  # postgres_instance_ocpu_count/postgres_instance_memory_in_gbs below can size it down to the
  # real minimum (1 OCPU/16GB) for dev/test rather than being stuck at a fixed preset's floor.
  description = "A real OCI PostgreSQL shape name (distinct from Compute/OKE shape names) -- verify against the current Supported Shapes page for the target region before applying, shape availability varies by region."
  type        = string
  default     = "PostgreSQL.VM.Standard.E5.Flex"
}

variable "postgres_instance_ocpu_count" {
  description = "Only meaningful when postgres_shape is a *.Flex shape (not one of its fixed N.NGB presets) -- OCI errors if this is set alongside a fixed-preset shape. Left null (omitted) by default since the fixed-preset shapes encode their own OCPU/memory. PostgreSQL.VM.Standard.E5.Flex's own real minimum is 1."
  type        = number
  default     = null
}

variable "postgres_instance_memory_in_gbs" {
  description = "See postgres_instance_ocpu_count's own comment -- same Flex-shape-only caveat. PostgreSQL.VM.Standard.E5.Flex's own real minimum is 16."
  type        = number
  default     = null
}

variable "postgres_admin_password" {
  description = "The db system administrator password. Required (Terraform will fail at apply, not silently proceed) whenever create_managed_postgres = true. Pass via TF_VAR_postgres_admin_password or a CI secret, never committed to terraform.tfvars."
  type        = string
  sensitive   = true
  default     = ""
}

variable "postgres_backup_start" {
  description = "24-hour \"HH:MM\" UTC time the daily backup window starts, per OCI's own oci_psql_db_system example."
  type        = string
  default     = "02:00"
}

variable "postgres_backup_retention_days" {
  description = "How many days a backup is retained after the db system itself is deleted -- the actual RPO-relevant knob. 30 matches infra/on-prem/backup.sh's own default retention for consistency across both deployment paths."
  type        = number
  default     = 30
}

variable "postgres_pitr_restore_days" {
  description = "Point-in-time recovery window in days -- how far back a restore can target between daily backups, not just to the last daily snapshot. Keep independently verified against OCI's own documented maximum before relying on a value here for a real RPO commitment."
  type        = number
  default     = 7
}

variable "postgres_subnet_id" {
  description = "B1 (docs/production-launch-roadmap.md): when the tenancy's real private subnet already exists outside this Terraform's own state (e.g. a VCN created by hand, or applied from a different machine whose state isn't available here), set this to that subnet's real OCID and the oci_psql_db_system resource targets it directly instead of oci_core_subnet.private.id. Left blank (the default) uses this module's own private subnet, which requires this same apply to also own the VCN -- verify which case actually applies before setting create_managed_postgres = true; importing a hand-built VCN into this module's state (terraform import) is the alternative to using this variable, not something this variable does for you."
  type        = string
  default     = ""
}

variable "redis_host" {
  type    = string
  default = ""
}

variable "redis_port" {
  type    = number
  default = 6379
}

# The variables below configure the oci_redis_redis_cluster resource itself
# (managed-services.tf), consumed only when create_managed_redis = true.

variable "redis_node_count" {
  description = "Total node count for a NONSHARDED cluster (this module's fixed cluster_mode). 1 is enough for Phase 1 partner scale -- B4's load test never came close to needing a cache tier at all, so this starts minimal rather than guessing headroom."
  type        = number
  default     = 1
}

variable "redis_node_memory_in_gbs" {
  type    = number
  default = 2
}

variable "redis_software_version" {
  description = "A real OCI Cache engine version string (e.g. \"REDIS_7_0\" or a VALKEY_* release) -- verify the exact current literal against the OCI console/API before applying, Oracle's own docs did not pin one definitive format at the time this was written."
  type        = string
  default     = "REDIS_7_0"
}

variable "redis_admin_password" {
  description = "Plaintext password for the real \"holos\" OCI Cache user this module creates -- Terraform hashes it (SHA-256, OCI Cache's own required format) before it reaches the resource, but the plaintext itself is what needs protecting. Required (apply fails, not silently proceeds) whenever create_managed_redis = true. Pass via TF_VAR_redis_admin_password or a CI secret, never committed to terraform.tfvars."
  type        = string
  sensitive   = true
  default     = ""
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
