resource "aws_cloudwatch_log_group" "app" {
  count             = var.enable_core_infrastructure ? 1 : 0
  name              = "/aws/eks/${local.name_prefix}/bank-voice-agent"
  retention_in_days = 30

  tags = local.common_tags
}

resource "aws_cloudwatch_log_group" "kafka" {
  count             = var.enable_core_infrastructure ? 1 : 0
  name              = "/aws/msk/${local.name_prefix}"
  retention_in_days = 30

  tags = local.common_tags
}

resource "aws_cloudwatch_metric_alarm" "rds_cpu_high" {
  count               = var.enable_core_infrastructure ? 1 : 0
  alarm_name          = "${local.name_prefix}-rds-cpu-high"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 3
  metric_name         = "CPUUtilization"
  namespace           = "AWS/RDS"
  period              = 300
  statistic           = "Average"
  threshold           = 80
  alarm_description   = "RDS CPU is above 80 percent for ${local.name_prefix}"

  dimensions = {
    DBInstanceIdentifier = aws_db_instance.postgres[0].id
  }

  tags = local.common_tags
}

resource "aws_cloudwatch_metric_alarm" "redis_cpu_high" {
  count               = var.enable_core_infrastructure ? 1 : 0
  alarm_name          = "${local.name_prefix}-redis-cpu-high"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 3
  metric_name         = "EngineCPUUtilization"
  namespace           = "AWS/ElastiCache"
  period              = 300
  statistic           = "Average"
  threshold           = 80
  alarm_description   = "Redis CPU is above 80 percent for ${local.name_prefix}"

  dimensions = {
    ReplicationGroupId = aws_elasticache_replication_group.redis[0].replication_group_id
  }

  tags = local.common_tags
}
