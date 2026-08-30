terraform {
  required_version = ">= 1.12.0"
  required_providers {
    oci = {
      source  = "oracle/oci"
      version = "~> 8.23"
    }
  }
}

provider "oci" {
  region = "ap-hyderabad-1"
}

variable "compartment_id" { type = string }
variable "subnet_id" {
  type        = string
  description = "Existing public subnet with an Internet Gateway route; no new VCN or NAT is created."
}
variable "vcn_id" { type = string }
variable "image_id" {
  type        = string
  description = "Ubuntu 24.04 aarch64 image OCID available in Hyderabad and compatible with A1 Flex."
}
variable "availability_domain" { type = string }
variable "ssh_public_key" { type = string }
variable "operator_cidr" {
  type        = string
  description = "Operator public IPv4 address with /32; never open SSH to the Internet."
  validation {
    condition     = can(cidrhost(var.operator_cidr, 0)) && endswith(var.operator_cidr, "/32")
    error_message = "Specify a single operator IPv4 /32."
  }
}

resource "oci_core_network_security_group" "dev" {
  compartment_id = var.compartment_id
  vcn_id         = var.vcn_id
  display_name   = "holos-dev"
}

resource "oci_core_network_security_group_security_rule" "https" {
  for_each                  = toset(["80", "443"])
  network_security_group_id = oci_core_network_security_group.dev.id
  direction                 = "INGRESS"
  protocol                  = "6"
  source                    = "0.0.0.0/0"
  tcp_options {
    destination_port_range {
      min = tonumber(each.value)
      max = tonumber(each.value)
    }
  }
}

resource "oci_core_network_security_group_security_rule" "ssh" {
  network_security_group_id = oci_core_network_security_group.dev.id
  direction                 = "INGRESS"
  protocol                  = "6"
  source                    = var.operator_cidr
  tcp_options {
    destination_port_range {
      min = 22
      max = 22
    }
  }
}

resource "oci_core_network_security_group_security_rule" "egress" {
  network_security_group_id = oci_core_network_security_group.dev.id
  direction                 = "EGRESS"
  protocol                  = "all"
  destination               = "0.0.0.0/0"
  destination_type          = "CIDR_BLOCK"
}

resource "oci_core_instance" "dev" {
  compartment_id      = var.compartment_id
  availability_domain = var.availability_domain
  display_name        = "holos-dev"
  shape               = "VM.Standard.A1.Flex"
  shape_config {
    ocpus         = 1
    memory_in_gbs = 6
  }
  create_vnic_details {
    subnet_id        = var.subnet_id
    assign_public_ip = true
    nsg_ids          = [oci_core_network_security_group.dev.id]
  }
  source_details {
    source_type             = "image"
    source_id               = var.image_id
    boot_volume_size_in_gbs = 50
  }
  metadata = {
    ssh_authorized_keys = var.ssh_public_key
  }
  freeform_tags = {
    project     = "holos"
    environment = "development"
  }
}

output "public_ip" { value = oci_core_instance.dev.public_ip }
output "instance_id" { value = oci_core_instance.dev.id }
