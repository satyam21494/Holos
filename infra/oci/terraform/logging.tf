# E2/D6 (docs/production-launch-roadmap.md): real, India-region log retention meeting
# CERT-In's 180-day requirement. Before this, LOG_DESTINATION/CENTRALIZED_LOG_SHIPPING_ENABLED
# (src/main/resources/application.yml) were pure status flags -- grep confirms nothing in the
# Java codebase ever reads them; log retention/shipping is correctly an infra-layer concern (the
# app just writes to stdout, 12-factor-style), but there was no infra anywhere that actually
# retained anything, so the flags described a capability that didn't exist yet.
#
# oci_logging_log_group/oci_logging_log are real, schema-verified resources (registry.terraform.io/
# providers/oracle/oci -- resources/logging_log_group, resources/logging_log). retention_duration
# on oci_logging_log is genuinely capped at 180 in 30-day increments (30/60/.../180) -- CERT-In's
# 180-day floor and this resource's own maximum are the same number, not a coincidence to tune
# later; 180 is both the requirement and the ceiling this resource can express.
#
# What this does NOT do: ship any actual log lines into the log group. The real shipping agent for
# OKE application logs is Oracle's own oci-kubernetes-monitoring quickstart (Fluentd DaemonSet +
# the OCI Logging Analytics output plugin) -- see infra/oci/README.md's "Centralized log shipping"
# section for the exact upstream manifests and the wiring this log group's OCID feeds into. That
# quickstart is consumed by reference (pinned URL, applied with kubectl), not vendored here --
# hand-copying its multi-hundred-line Fluentd <source>/<filter>/<match> config from a summary
# risks silent drift from the real thing, which is worse than pointing at the upstream original.
# Genuinely blocked on live OCI access to actually apply and verify, same as B1/C2.

resource "oci_logging_log_group" "app" {
  count = var.create_log_shipping ? 1 : 0

  compartment_id = var.compartment_id
  display_name   = "${local.name_prefix}-app-logs"
  description    = "Application/container log destination for centralized log shipping (E2), retained to satisfy CERT-In's 180-day requirement (D6)."

  freeform_tags = local.common_tags
}

resource "oci_logging_log" "app" {
  count = var.create_log_shipping ? 1 : 0

  display_name = "${local.name_prefix}-app-log"
  log_group_id = oci_logging_log_group.app[0].id
  log_type     = "CUSTOM"
  is_enabled   = true

  # Maximum the resource supports, and exactly CERT-In's floor -- see header comment.
  retention_duration = 180

  freeform_tags = local.common_tags
}
