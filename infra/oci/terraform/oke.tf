resource "oci_containerengine_cluster" "main" {
  compartment_id     = var.compartment_id
  kubernetes_version = var.kubernetes_version
  name               = "${local.name_prefix}-oke"
  vcn_id             = oci_core_vcn.main.id

  cluster_pod_network_options {
    cni_type = "OCI_VCN_IP_NATIVE"
  }

  endpoint_config {
    is_public_ip_enabled = var.cluster_endpoint_public
    subnet_id            = oci_core_subnet.public.id
  }

  options {
    service_lb_subnet_ids = [oci_core_subnet.public.id]
  }

  freeform_tags = local.common_tags
}

# var.node_image_id previously had no default, forcing a manual OCID lookup (region- and
# Kubernetes-version-specific, with no sane hardcoded value) before this module was usable at
# all. Auto-discovers the newest compatible, non-ARM Oracle Linux image instead -- the same
# oci_containerengine_node_pool_option data source Oracle's own terraform-oci-oke module uses for
# this (github.com/oracle-terraform-modules/terraform-oci-oke#258), not assumed. Excludes aarch64
# images since node_shape (VM.Standard.E4.Flex) is an x86 shape; set node_image_id explicitly if a
# specific image needs to be pinned instead of always tracking the latest.
data "oci_containerengine_node_pool_option" "images" {
  node_pool_option_id = oci_containerengine_cluster.main.id
}

locals {
  oke_compatible_image_names = [
    for s in data.oci_containerengine_node_pool_option.images.sources : s.source_name
    if s.source_type == "IMAGE"
    && can(regex("(?i)oracle-linux", s.source_name))
    && !can(regex("(?i)aarch64", s.source_name))
  ]
  oke_image_id_by_name = {
    for s in data.oci_containerengine_node_pool_option.images.sources : s.source_name => s.image_id
    if s.source_type == "IMAGE"
  }
  # Image names embed a sortable date (e.g. "Oracle-Linux-8.10-2024.09.30-0") -- lexicographic
  # descending puts the newest first, the same assumption Oracle's own module issue above relies on.
  oke_latest_compatible_image_name = length(local.oke_compatible_image_names) > 0 ? reverse(sort(local.oke_compatible_image_names))[0] : null
  resolved_node_image_id = var.node_image_id != "" ? var.node_image_id : (
    local.oke_latest_compatible_image_name != null ? local.oke_image_id_by_name[local.oke_latest_compatible_image_name] : null
  )
}

resource "oci_containerengine_node_pool" "main" {
  cluster_id         = oci_containerengine_cluster.main.id
  compartment_id     = var.compartment_id
  kubernetes_version = var.kubernetes_version
  name               = "${local.name_prefix}-nodes"
  node_shape         = var.node_shape

  node_shape_config {
    memory_in_gbs = var.node_memory_in_gbs
    ocpus         = var.node_ocpus
  }

  node_source_details {
    image_id    = local.resolved_node_image_id
    source_type = "IMAGE"
  }

  node_config_details {
    size = var.node_pool_size

    placement_configs {
      availability_domain = data.oci_identity_availability_domains.available.availability_domains[0].name
      subnet_id           = oci_core_subnet.private.id
    }

    node_pool_pod_network_option_details {
      cni_type = "OCI_VCN_IP_NATIVE"
    }
  }

  node_pool_cycling_details {
    is_node_cycling_enabled = true
    maximum_surge           = "1"
    maximum_unavailable     = "0"
  }

  freeform_tags = local.common_tags
}

data "oci_containerengine_cluster_kube_config" "main" {
  cluster_id    = oci_containerengine_cluster.main.id
  token_version = "2.0.0"
}
