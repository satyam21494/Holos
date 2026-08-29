# node_pool_min_size/node_pool_max_size existed as variables with nothing that ever consumed
# them -- the same dead-variable gap create_managed_postgres/create_managed_redis had before this
# pass, just for the OKE node pool instead of a managed data service. This wires them to a real
# OKE Cluster Autoscaler managed add-on (oci_containerengine_addon, "ClusterAutoscaler") -- not a
# hand-rolled Helm chart or K8s manifest, the actual OCI-native path -- with the instance-principal
# IAM policy Oracle's own cluster-autoscaler documentation requires. Every argument name and IAM
# statement here was verified against Oracle's own docs and the provider's own
# examples/container_engine/addons/main.tf before writing this, not assumed:
# docs.oracle.com/en-us/iaas/Content/ContEng/Tasks/contengusingclusterautoscaler_topic-Working_with_Cluster_Autoscaler_as_Cluster_Add-on.htm

resource "oci_identity_dynamic_group" "cluster_autoscaler" {
  count = var.enable_cluster_autoscaler ? 1 : 0

  # Dynamic groups are always tenancy-scoped, not compartment-scoped -- an OCI IAM constraint,
  # not a choice made here (confirmed against Oracle's own docs, not assumed).
  compartment_id = var.tenancy_ocid
  name           = "${local.name_prefix}-cluster-autoscaler"
  description    = "Matches the OKE worker node instances the Cluster Autoscaler add-on runs on, for instance-principal auth to the OCI API."
  matching_rule  = "ALL {instance.compartment.id = '${var.compartment_id}'}"
}

resource "oci_identity_policy" "cluster_autoscaler" {
  count = var.enable_cluster_autoscaler ? 1 : 0

  compartment_id = var.compartment_id
  name           = "${local.name_prefix}-cluster-autoscaler"
  description    = "Lets the Cluster Autoscaler add-on resize the OKE node pool it manages."
  statements = [
    "Allow dynamic-group ${oci_identity_dynamic_group.cluster_autoscaler[0].name} to manage cluster-node-pools in compartment id ${var.compartment_id}",
    "Allow dynamic-group ${oci_identity_dynamic_group.cluster_autoscaler[0].name} to manage instance-family in compartment id ${var.compartment_id}",
    "Allow dynamic-group ${oci_identity_dynamic_group.cluster_autoscaler[0].name} to use subnets in compartment id ${var.compartment_id}",
    "Allow dynamic-group ${oci_identity_dynamic_group.cluster_autoscaler[0].name} to read virtual-network-family in compartment id ${var.compartment_id}",
    "Allow dynamic-group ${oci_identity_dynamic_group.cluster_autoscaler[0].name} to use vnics in compartment id ${var.compartment_id}",
    "Allow dynamic-group ${oci_identity_dynamic_group.cluster_autoscaler[0].name} to inspect compartments in compartment id ${var.compartment_id}",
  ]
}

resource "oci_containerengine_addon" "cluster_autoscaler" {
  count = var.enable_cluster_autoscaler ? 1 : 0

  addon_name                       = "ClusterAutoscaler"
  cluster_id                       = oci_containerengine_cluster.main.id
  remove_addon_resources_on_delete = true

  # authType=instance (the default) matches the instance-principal IAM policy above -- the
  # workload-identity alternative Oracle also documents needs an Enhanced cluster
  # (oci_containerengine_cluster's type field, not set here) and its own, different policy
  # shape; not used, to keep this on the simpler Basic-cluster-compatible path.
  configurations {
    key   = "nodes"
    value = "${var.node_pool_min_size}:${var.node_pool_max_size}:${oci_containerengine_node_pool.main.id}"
  }
  configurations {
    key   = "authType"
    value = "instance"
  }

  depends_on = [oci_identity_policy.cluster_autoscaler]
}
