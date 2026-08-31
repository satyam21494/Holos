# C2 (docs/production-launch-roadmap.md): the real secrets path for production. Before this,
# real secrets flowed as CI-injected env vars straight into a plain Kubernetes Secret
# (infra/oci/deploy.sh) -- working, but rotation needs a redeploy, not automatic, and there was
# no OCI Vault at all to point at. This mirrors the exact architecture the app's own
# infra/k8s/base already uses for AWS (External Secrets Operator pulling ONE JSON secret and
# flattening it into the runtime Kubernetes Secret -- see infra/k8s/base/external-secret.yaml/
# external-secret-store.yaml and their own external-secrets-README.md) rather than inventing a
# different shape for OCI. Every resource/argument name and the ESO YAML shape referenced from
# the K8s overlay were verified against Oracle's own provider docs and external-secrets.io's own
# Oracle Vault provider docs before writing this, not assumed.

resource "oci_kms_vault" "secrets" {
  count = var.enable_vault_secrets ? 1 : 0

  compartment_id = var.compartment_id
  display_name   = "${local.name_prefix}-vault"
  vault_type     = "DEFAULT"

  freeform_tags = local.common_tags
}

resource "oci_kms_key" "secrets" {
  count = var.enable_vault_secrets ? 1 : 0

  compartment_id      = var.compartment_id
  display_name        = "${local.name_prefix}-secrets-key"
  management_endpoint = oci_kms_vault.secrets[0].management_endpoint

  key_shape {
    algorithm = "AES"
    length    = 32
  }

  freeform_tags = local.common_tags
}

# One JSON-blob secret, not one oci_vault_secret per env var -- the same shape
# infra/k8s/base/external-secret.yaml already extracts from AWS Secrets Manager
# (dataFrom.extract), just re-pointed at OCI Vault. app_secrets is deliberately generic (any
# runtime env var deploy.sh currently injects directly: DATABASE_PASSWORD, REDIS_PASSWORD,
# OPENAI_API_KEY, ADMIN_PASSWORD, etc.) rather than one Terraform variable per secret.
resource "oci_vault_secret" "app_runtime" {
  count = var.enable_vault_secrets ? 1 : 0

  compartment_id = var.compartment_id
  vault_id       = oci_kms_vault.secrets[0].id
  key_id         = oci_kms_key.secrets[0].id
  secret_name    = "${local.name_prefix}-app-runtime"
  description    = "Runtime env vars for the Holos app, extracted as one JSON blob by the ExternalSecret in infra/k8s/overlays/oci-prod."

  secret_content {
    content_type = "BASE64"
    content      = base64encode(jsonencode(var.app_secrets))
  }

  freeform_tags = local.common_tags
}

# Instance-principal auth, the same choice autoscaling.tf made for the Cluster Autoscaler and for
# the same reason: Workload Identity needs an Enhanced cluster (oci_containerengine_cluster's
# type field, not set in this module) and a different policy shape. A dedicated dynamic group
# here, not a reuse of autoscaling.tf's, for least-privilege separation: the policy below grants
# read secret-family, no autoscaler node-pool permissions, and vice versa.
#
# C2 update: this originally matched every instance in the whole compartment (a real, if
# accidental, over-grant -- the two unrelated website VMs in the same compartment would also
# have been able to read this secret). The compose-based deployment path (infra/oci/dev/
# fetch-secrets-from-vault.sh) has no OKE worker-node pool to match at all -- it runs on one
# specific Compute instance -- so var.secrets_reader_instance_id, when set, narrows the rule to
# exactly that instance's own OCID instead. Left unset (the default) preserves the original
# compartment-wide rule so this is not a breaking change to an existing OKE-based apply.
resource "oci_identity_dynamic_group" "secrets_reader" {
  count = var.enable_vault_secrets ? 1 : 0

  compartment_id = var.tenancy_ocid
  name           = "${local.name_prefix}-secrets-reader"
  description    = "Matches the instance(s) authorized to read the app's runtime secret from OCI Vault -- either every instance in the compartment (the OKE worker-node-pool default) or one specific instance when var.secrets_reader_instance_id is set."
  matching_rule = var.secrets_reader_instance_id != "" ? (
    "ALL {instance.id = '${var.secrets_reader_instance_id}'}"
    ) : (
    "ALL {instance.compartment.id = '${var.compartment_id}'}"
  )
}

resource "oci_identity_policy" "secrets_reader" {
  count = var.enable_vault_secrets ? 1 : 0

  compartment_id = var.compartment_id
  name           = "${local.name_prefix}-secrets-reader"
  description    = "Lets the authorized instance(s) (see oci_identity_dynamic_group.secrets_reader) read the app's runtime secret from OCI Vault."
  statements = [
    "Allow dynamic-group ${oci_identity_dynamic_group.secrets_reader[0].name} to read secret-family in compartment id ${var.compartment_id}",
  ]
}
