resource "aws_db_subnet_group" "postgres" {
  count      = var.enable_core_infrastructure ? 1 : 0
  name       = "${local.name_prefix}-postgres"
  subnet_ids = aws_subnet.private[*].id

  tags = merge(local.common_tags, {
    Name = "${local.name_prefix}-postgres"
  })
}

resource "aws_db_instance" "postgres" {
  count                      = var.enable_core_infrastructure ? 1 : 0
  identifier                 = "${local.name_prefix}-postgres"
  engine                     = "postgres"
  engine_version             = "16"
  instance_class             = var.db_instance_class
  allocated_storage          = var.db_allocated_storage_gb
  max_allocated_storage      = var.db_max_allocated_storage_gb
  storage_encrypted          = true
  db_name                    = var.database_name
  username                   = var.app_secret_values.database_username
  password                   = var.app_secret_values.database_password
  db_subnet_group_name       = aws_db_subnet_group.postgres[0].name
  vpc_security_group_ids     = [aws_security_group.app_private[0].id]
  multi_az                   = var.db_multi_az
  backup_retention_period    = var.db_backup_retention_days
  deletion_protection        = true
  skip_final_snapshot        = false
  final_snapshot_identifier  = "${local.name_prefix}-postgres-final"
  auto_minor_version_upgrade = true
  publicly_accessible        = false

  tags = local.common_tags
}

resource "aws_elasticache_subnet_group" "redis" {
  count      = var.enable_core_infrastructure ? 1 : 0
  name       = "${local.name_prefix}-redis"
  subnet_ids = aws_subnet.private[*].id

  tags = local.common_tags
}

resource "aws_elasticache_replication_group" "redis" {
  count                      = var.enable_core_infrastructure ? 1 : 0
  replication_group_id       = "${local.name_prefix}-redis"
  description                = "Redis cache and session store for ${local.name_prefix}"
  engine                     = "redis"
  engine_version             = "7.1"
  node_type                  = var.redis_node_type
  num_cache_clusters         = var.redis_num_cache_clusters
  subnet_group_name          = aws_elasticache_subnet_group.redis[0].name
  security_group_ids         = [aws_security_group.app_private[0].id]
  at_rest_encryption_enabled = true
  transit_encryption_enabled = true
  auth_token                 = var.app_secret_values.redis_password
  automatic_failover_enabled = var.redis_num_cache_clusters > 1
  multi_az_enabled           = var.redis_num_cache_clusters > 1

  tags = local.common_tags
}

resource "aws_msk_configuration" "kafka" {
  count          = var.enable_core_infrastructure ? 1 : 0
  name           = "${local.name_prefix}-kafka"
  kafka_versions = ["3.6.0"]

  server_properties = <<-PROPERTIES
    auto.create.topics.enable=false
    default.replication.factor=2
    min.insync.replicas=1
    num.partitions=6
  PROPERTIES
}

resource "aws_msk_cluster" "kafka" {
  count                  = var.enable_core_infrastructure ? 1 : 0
  cluster_name           = "${local.name_prefix}-kafka"
  kafka_version          = "3.6.0"
  number_of_broker_nodes = var.msk_broker_count

  broker_node_group_info {
    instance_type   = var.msk_instance_type
    client_subnets  = aws_subnet.private[*].id
    security_groups = [aws_security_group.app_private[0].id]

    storage_info {
      ebs_storage_info {
        volume_size = var.msk_ebs_volume_size_gb
      }
    }
  }

  configuration_info {
    arn      = aws_msk_configuration.kafka[0].arn
    revision = aws_msk_configuration.kafka[0].latest_revision
  }

  encryption_info {
    encryption_in_transit {
      client_broker = "TLS"
      in_cluster    = true
    }
  }

  logging_info {
    broker_logs {
      cloudwatch_logs {
        enabled   = true
        log_group = aws_cloudwatch_log_group.kafka[0].name
      }
    }
  }

  tags = local.common_tags
}
