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

variable "monthly_budget_usd" {
  description = "Monthly spending, before credits, that the alerts are measured against."
  type        = number
  default     = 20

  validation {
    condition     = var.monthly_budget_usd > 0
    error_message = "The budget must be greater than 0."
  }
}

variable "alert_email" {
  description = "Address that receives the budget alerts. Set it in terraform.tfvars (not in Git)."
  type        = string

  validation {
    condition     = can(regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", var.alert_email))
    error_message = "alert_email must be a valid email address."
  }
}
