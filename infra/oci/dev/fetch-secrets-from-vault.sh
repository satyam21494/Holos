#!/usr/bin/env bash
# C2 (docs/production-launch-roadmap.md): pulls real secrets from OCI Vault
# (infra/oci/terraform/vault.tf's oci_vault_secret.app_runtime, enable_vault_secrets = true) and
# merges them into runtime.env, instead of runtime.env's plaintext content (written once by
# env.mjs init) being the only copy of every credential that ever exists. Rotation becomes: update
# app_secrets in Terraform, apply, re-run this script, restart the container -- not hand-editing a
# file over SSH.
#
# Requires the OCI CLI installed on this VM and instance-principal auth: the
# oci_identity_dynamic_group/oci_identity_policy pair in vault.tf grants read access to any
# instance in the compartment by default -- narrow that to this specific VM's OCID
# (secrets_reader_instance_id) before applying it for real, and apply it yourself; this repo's
# automation does not create IAM policy in a live tenancy.
#
# Usage: SECRET_OCID=ocid1.vaultsecret.oc1... ./fetch-secrets-from-vault.sh
set -euo pipefail
cd "$(dirname "$0")"
umask 077

: "${SECRET_OCID:?Set SECRET_OCID to the real oci_vault_secret.app_runtime OCID from terraform output}"

if ! command -v oci >/dev/null 2>&1; then
  echo "OCI CLI not found -- install it on this VM first (docs.oracle.com/en-us/iaas/Content/API/SDKDocs/cliinstall.htm)" >&2
  exit 1
fi
if [[ ! -f runtime.env ]]; then
  echo "runtime.env does not exist -- run env.mjs init first to establish the non-secret deployment config" >&2
  exit 1
fi

secrets_file=$(mktemp)
trap 'rm -f "$secrets_file"' EXIT

echo "Fetching secret bundle from OCI Vault (instance-principal auth)..."
# --query/--raw-output extracts the base64 content field directly (confirmed against OCI CLI's
# own command reference: the response is wrapped in a top-level "data" key, and the field is
# secret-bundle-content.content -- not assumed); the base64 decode happens in a second, plain
# step so a malformed response fails with a clear "invalid base64" rather than a confusing
# JMESPath error.
oci secrets secret-bundle get --secret-id "$SECRET_OCID" --auth instance_principal \
  --query 'data."secret-bundle-content".content' --raw-output | base64 -d > "$secrets_file"

node env.mjs merge runtime.env "$secrets_file"
echo "runtime.env updated from Vault secret $SECRET_OCID."
echo "Restart the app container for the new values to take effect: docker compose --env-file runtime.env -f compose.yaml up -d --wait app"
