data "aws_route53_zone" "public" {
  count        = var.create_route53_records && var.route53_zone_name != "" ? 1 : 0
  name         = var.route53_zone_name
  private_zone = false
}

resource "aws_acm_certificate" "app" {
  count             = var.enable_core_infrastructure && var.enable_acm_certificate ? 1 : 0
  domain_name       = var.domain_name
  validation_method = "DNS"

  lifecycle {
    create_before_destroy = true
  }

  tags = local.common_tags
}

resource "aws_route53_record" "app_certificate_validation" {
  for_each = var.enable_core_infrastructure && var.enable_acm_certificate && var.create_route53_records && var.route53_zone_name != "" ? {
    for option in aws_acm_certificate.app[0].domain_validation_options : option.domain_name => {
      name   = option.resource_record_name
      record = option.resource_record_value
      type   = option.resource_record_type
    }
  } : {}

  allow_overwrite = true
  name            = each.value.name
  records         = [each.value.record]
  ttl             = 60
  type            = each.value.type
  zone_id         = data.aws_route53_zone.public[0].zone_id
}

resource "aws_acm_certificate_validation" "app" {
  count                   = var.enable_core_infrastructure && var.enable_acm_certificate && var.create_route53_records && var.route53_zone_name != "" ? 1 : 0
  certificate_arn         = aws_acm_certificate.app[0].arn
  validation_record_fqdns = [for record in aws_route53_record.app_certificate_validation : record.fqdn]
}

resource "aws_route53_record" "app_alias" {
  count   = var.create_route53_records && var.route53_zone_name != "" && var.alb_dns_name != "" && var.alb_zone_id != "" ? 1 : 0
  zone_id = data.aws_route53_zone.public[0].zone_id
  name    = var.domain_name
  type    = "A"

  alias {
    name                   = var.alb_dns_name
    zone_id                = var.alb_zone_id
    evaluate_target_health = true
  }
}
