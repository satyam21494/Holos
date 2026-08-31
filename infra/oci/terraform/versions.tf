terraform {
  required_version = ">= 1.12.0"

  required_providers {
    oci = {
      source  = "oracle/oci"
      version = "~> 8.23.0"
    }
  }

  # For production, configure the OCI Object Storage S3-compatible backend or
  # another approved remote Terraform backend before applying from CI.
  #
  # B1 (docs/production-launch-roadmap.md): local state on one machine is not a safe place to
  # keep the state for a real managed database -- uncomment and fill in real values (never commit
  # the customer secret key; pass via AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY env vars, which the
  # S3-compatible backend reads the same way the real AWS S3 backend does) before running
  # `terraform apply` with create_managed_postgres = true:
  #
  # backend "s3" {
  #   bucket                      = "<a bucket you create first, e.g. holos-terraform-state>"
  #   key                         = "oci/terraform.tfstate"
  #   region                      = "us-ashburn-1" # OCI's S3-compatible API ignores this value but Terraform's S3 backend requires it be set
  #   endpoints = {
  #     s3 = "https://<object-storage-namespace>.compat.objectstorage.ap-hyderabad-1.oraclecloud.com"
  #   }
  #   skip_region_validation      = true
  #   skip_credentials_validation = true
  #   skip_requesting_account_id  = true
  #   skip_s3_checksum            = true
  #   force_path_style            = true
  # }
  #
  # <object-storage-namespace> is the tenancy's Object Storage namespace (Console: Storage ->
  # Buckets -> the namespace shown above the bucket list, not the tenancy name itself), and the
  # credentials are an Object Storage customer secret key generated for the applying user
  # (Console: Identity -> Users -> <user> -> Customer Secret Keys), not the OCI API signing key
  # used for the `provider "oci"` block below.
}

provider "oci" {
  region = var.region
}
