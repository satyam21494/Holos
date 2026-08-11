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
    image_id    = var.node_image_id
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
