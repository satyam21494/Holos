# OCI services can be provisioned here once the target compartment, shape,
# backup policy, and private endpoint design are approved. The application
# remains provider-neutral and consumes the connection values below.

# B1/B3 (docs/production-launch-roadmap.md): the real target infra is OCI, and this resource
# was previously just a placeholder comment -- create_managed_postgres existed as a variable
# with nothing that ever consumed it. This is a real "OCI Database with PostgreSQL" system
# (oci_psql_db_system, a distinct OCI service from Compute-hosted Postgres or MySQL HeatWave),
# in the private subnet, with a real daily backup policy and point-in-time recovery window --
# not "the cloud provider backs it up" left unconfigured. Schema verified against Oracle's own
# provider docs and example (registry.terraform.io/providers/oracle/oci, examples/psql/main.tf)
# before writing this, not assumed.
resource "oci_psql_db_system" "postgres" {
  count = var.create_managed_postgres ? 1 : 0

  compartment_id = var.compartment_id
  display_name   = "${local.name_prefix}-postgres"
  db_version     = var.postgres_db_version
  shape          = var.postgres_shape
  system_type    = "OCI_OPTIMIZED_STORAGE"
  instance_count = 1

  # Only meaningful (and only sent) when postgres_shape is a *.Flex shape -- both variables
  # default to null, which Terraform omits from the request rather than sending an explicit
  # null, so this is a no-op against one of the shape's fixed N.NGB presets.
  instance_ocpu_count         = var.postgres_instance_ocpu_count
  instance_memory_size_in_gbs = var.postgres_instance_memory_in_gbs

  network_details {
    # See postgres_subnet_id's own description: defaults to this module's own private subnet,
    # but can target a subnet this Terraform doesn't manage at all (a hand-built VCN, or one
    # applied from state that isn't available here) -- verify which case applies before relying
    # on either.
    subnet_id = var.postgres_subnet_id != "" ? var.postgres_subnet_id : oci_core_subnet.private.id
  }

  storage_details {
    system_type           = "OCI_OPTIMIZED_STORAGE"
    is_regionally_durable = true
  }

  credentials {
    username = var.postgres_username
    password_details {
      password_type = "PLAIN_TEXT"
      password      = var.postgres_admin_password
    }
  }

  # The actual B3 fix: a real, configured backup policy and PITR window, not left at whatever
  # OCI defaults to (or entirely unset, since this resource didn't exist before this change).
  management_policy {
    backup_policy {
      kind           = "DAILY"
      backup_start   = var.postgres_backup_start
      retention_days = var.postgres_backup_retention_days
    }
    pitr_policy {
      kind         = "STANDARD"
      restore_days = var.postgres_pitr_restore_days
    }
  }

  freeform_tags = local.common_tags
}

# Surfaces the real connection endpoint once the db system above exists, so it can be copied into
# postgres_host / production.env rather than requiring a manual console lookup after every apply.
data "oci_psql_db_system_connection_detail" "postgres" {
  count        = var.create_managed_postgres ? 1 : 0
  db_system_id = oci_psql_db_system.postgres[0].id
}

# create_managed_redis had the same gap create_managed_postgres did before B3: a variable with
# nothing that ever consumed it. This is a real "OCI Cache" Redis cluster (oci_redis_redis_cluster,
# a distinct managed service from Compute-hosted Redis), private-subnet-only, with a real
# password-authenticated cache user rather than left unauthenticated -- REDIS_PASSWORD is already
# a real config knob the app reads (application.yml's prod profile), it just had nothing real to
# point at for the managed-Redis path. Schema verified against Oracle's own provider docs and
# real example (docs.oracle.com/en-us/iaas/Content/ocicache/terraform-config-cache-user.htm)
# before writing this, not assumed.
resource "oci_redis_redis_cluster" "cache" {
  count = var.create_managed_redis ? 1 : 0

  compartment_id     = var.compartment_id
  display_name       = "${local.name_prefix}-redis"
  subnet_id          = oci_core_subnet.private.id
  cluster_mode       = "NONSHARDED"
  node_count         = var.redis_node_count
  node_memory_in_gbs = var.redis_node_memory_in_gbs
  software_version   = var.redis_software_version

  freeform_tags = local.common_tags
}

# A real authenticated cache user, not an open cache -- OCI Cache's password field is a SHA-256
# hex digest (Redis ACL's own hashing scheme, which OCI Cache is built on; verified against
# Oracle's own docs, not assumed), which Terraform's built-in sha256() computes directly so the
# plaintext password itself is what needs protecting (TF_VAR_redis_admin_password / a CI secret),
# not a second hashing step done out-of-band.
resource "oci_redis_oci_cache_user" "default" {
  count = var.create_managed_redis ? 1 : 0

  compartment_id = var.compartment_id
  name           = "holos"
  description    = "Application user for the Holos session cache."
  acl_string     = "on ~* &* +@all"
  status         = "ON"

  authentication_mode {
    authentication_type = "PASSWORD"
    hashed_passwords    = [sha256(var.redis_admin_password)]
  }

  depends_on = [oci_redis_redis_cluster.cache]
}

resource "oci_redis_redis_cluster_attach_oci_cache_user" "default" {
  count = var.create_managed_redis ? 1 : 0

  redis_cluster_id = oci_redis_redis_cluster.cache[0].id
  oci_cache_users  = [oci_redis_oci_cache_user.default[0].id]

  depends_on = [oci_redis_oci_cache_user.default]
}

resource "oci_streaming_stream_pool" "events" {
  count          = var.create_managed_streaming ? 1 : 0
  compartment_id = var.compartment_id
  name           = var.stream_pool_name

  kafka_settings {
    auto_create_topics_enable = false
    log_retention_hours       = 168
    num_partitions            = 3
  }
}
