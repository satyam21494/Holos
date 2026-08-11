# OCI services can be provisioned here once the target compartment, shape,
# backup policy, and private endpoint design are approved. The application
# remains provider-neutral and consumes the connection values below.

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
