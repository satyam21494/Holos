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

  network_details {
    subnet_id = oci_core_subnet.private.id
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
