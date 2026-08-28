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

output "managed_postgres_db_system_id" {
  value = try(oci_psql_db_system.postgres[0].id, null)
}

output "managed_postgres_endpoint" {
  description = "Copy fqdn/port into postgres_host/postgres_port (or production.env's POSTGRES_HOST/POSTGRES_PORT) once created -- Terraform provisions the db system, the app still reads its connection details from env vars, not from Terraform state directly."
  value       = try(data.oci_psql_db_system_connection_detail.postgres[0].primary_db_endpoint, null)
}
