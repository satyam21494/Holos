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
}

provider "oci" {
  region = var.region
}
