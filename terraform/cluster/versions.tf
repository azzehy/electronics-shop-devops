terraform {
  required_version = ">= 1.15"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.23"
    }
  }

  # The state lives in the bucket created by ../foundations. Its name contains the
  # account id, so it is given at init time instead of being written here (see README).
  backend "s3" {
    key          = "cluster/terraform.tfstate"
    region       = "eu-north-1"
    encrypt      = true
    use_lockfile = true # two applies can't run at the same time
  }
}

provider "aws" {
  region = var.region

  default_tags {
    tags = {
      Project   = var.project
      ManagedBy = "terraform"
      Stack     = "cluster"
    }
  }
}
