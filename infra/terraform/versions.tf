terraform {
  required_version = ">= 1.9.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }

  # Configure a remote backend per environment before production use.
  # Example: S3 + DynamoDB lock table, Terraform Cloud, or your cloud equivalent.
}
