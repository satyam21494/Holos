output "oke_cluster_id" {
  value = oci_containerengine_cluster.main.id
}

output "oke_cluster_name" {
  value = oci_containerengine_cluster.main.name
}

output "oke_kubeconfig" {
  description = "Sensitive kubeconfig content for the OKE cluster. Prefer OCI CLI kubeconfig generation in CI."
  value       = data.oci_containerengine_cluster_kube_config.main.content
  sensitive   = true
}

output "vcn_id" {
  value = oci_core_vcn.main.id
}

output "public_subnet_id" {
  value = oci_core_subnet.public.id
}

output "private_subnet_id" {
  value = oci_core_subnet.private.id
}

output "stream_pool_id" {
  value = try(oci_streaming_stream_pool.events[0].id, null)
}
