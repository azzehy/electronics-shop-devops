variable "project" {
  description = "Prefix of every resource name."
  type        = string
  default     = "electronics-shop"
}

variable "region" {
  description = "AWS region. This account is assigned to Stockholm."
  type        = string
  default     = "eu-north-1"
}

variable "vpc_cidr" {
  description = "Private address range of the network."
  type        = string
  default     = "10.0.0.0/16"

  validation {
    condition     = can(cidrsubnet(var.vpc_cidr, 4, 1))
    error_message = "vpc_cidr must be a valid range, large enough to be split into 16 subnets."
  }
}

variable "zone_count" {
  description = "Number of availability zones (separate data centers) to use. EKS needs at least 2."
  type        = number
  default     = 2

  validation {
    condition     = var.zone_count >= 2 && var.zone_count <= 3
    error_message = "zone_count must be 2 or 3."
  }
}

variable "kubernetes_version" {
  description = "Kubernetes version of the cluster."
  type        = string
  default     = "1.37"
}

variable "admin_cidrs" {
  description = "Internet addresses allowed to reach the Kubernetes API. Set it in terraform.tfvars (not in Git)."
  type        = list(string)

  validation {
    condition = length(var.admin_cidrs) > 0 && alltrue([
      for cidr in var.admin_cidrs : can(cidrnetmask(cidr)) && !endswith(cidr, "/0")
    ])
    error_message = "Give at least one address like \"203.0.113.7/32\". Opening the API to everyone (/0) is refused."
  }
}

variable "node_instance_type" {
  description = "Type of server. m7i-flex.large (2 vCPU, 8 GB) is the largest one the AWS Free plan allows."
  type        = string
  default     = "m7i-flex.large"
}

variable "node_count" {
  description = "Number of servers. Each one is billed by the hour."
  type        = number
  default     = 2

  validation {
    condition     = var.node_count >= 1 && var.node_count <= 3
    error_message = "node_count must be between 1 and 3, to keep the cost under control."
  }
}

variable "node_disk_gb" {
  description = "Disk of each server, mostly for container images."
  type        = number
  default     = 30
}
