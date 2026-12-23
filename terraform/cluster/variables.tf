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
