terraform {
  required_version = ">= 1.15"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.23" # 6.23 understands `aws login`; 7.x could break things
    }
  }

  # No backend here: this folder creates the bucket that stores the state of the
  # others, so its own (tiny) state stays on the laptop, out of Git.
}

# Credentials are never written here. Terraform uses the profile in AWS_PROFILE.
provider "aws" {
  region = var.region

  default_tags {
    tags = {
      Project   = var.project
      ManagedBy = "terraform"
      Stack     = "foundations"
    }
  }
}
