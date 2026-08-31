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

output "managed_redis_cluster_id" {
  value = try(oci_redis_redis_cluster.cache[0].id, null)
}

output "managed_redis_primary_endpoint" {
  description = "Copy into redis_host/production.env's REDIS_HOST once created, the same way managed_postgres_endpoint works -- REDIS_PORT stays the standard 6379 (OCI Cache doesn't expose a separate port attribute; verify against the console if that changes)."
  value       = try(oci_redis_redis_cluster.cache[0].primary_fqdn, null)
}

output "cluster_autoscaler_addon_state" {
  value = try(oci_containerengine_addon.cluster_autoscaler[0].state, null)
}

output "vault_id" {
  value = try(oci_kms_vault.secrets[0].id, null)
}

output "vault_secret_name" {
  description = "The value infra/k8s/overlays/oci-prod/oci-external-secret.yaml's dataFrom.extract.key must match -- ExternalSecret references OCI Vault secrets by name, not OCID (the same 'keep the key aligned with Terraform output' discipline infra/k8s/base's own AWS README already documents)."
  value       = try(oci_vault_secret.app_runtime[0].secret_name, null)
}

output "vault_secret_id" {
  description = "C2's Compose-path consumer -- infra/oci/dev/fetch-secrets-from-vault.sh's SECRET_OCID. Unlike vault_secret_name (which ExternalSecret looks up by name), the OCI CLI's `secrets secret-bundle get` needs the actual OCID."
  value       = try(oci_vault_secret.app_runtime[0].id, null)
}

output "log_group_id" {
  description = "OCID to substitute for <OCI_LOG_ANALYTICS_LOG_GROUP_ID> in the upstream Fluentd DaemonSet manifest -- see infra/oci/README.md's 'Centralized log shipping' section."
  value       = try(oci_logging_log_group.app[0].id, null)
}

output "log_id" {
  value = try(oci_logging_log.app[0].id, null)
}
