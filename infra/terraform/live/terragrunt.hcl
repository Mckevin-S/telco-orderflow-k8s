# Configuration commune à tous les environnements : état distant chiffré, verrouillé par DynamoDB.
locals {
  env = read_terragrunt_config(find_in_parent_folders("env.hcl")).locals
}

remote_state {
  backend = "s3"
  generate = {
    path      = "backend.tf"
    if_exists = "overwrite_terragrunt"
  }
  config = {
    bucket         = "orderflow-terraform-state"
    key            = "${path_relative_to_include()}/terraform.tfstate"
    region         = "eu-west-3"
    encrypt        = true
    dynamodb_table = "orderflow-terraform-locks"
  }
}

generate "providers" {
  path      = "providers.tf"
  if_exists = "overwrite_terragrunt"
  contents  = <<-EOT
    provider "aws" {
      region = "eu-west-3"
      default_tags { tags = { project = "orderflow", environment = "${local.env.environment}" } }
    }
    provider "azurerm" {
      features {}
    }
    provider "google" {
      project = "${local.env.gcp_project}"
    }
  EOT
}
