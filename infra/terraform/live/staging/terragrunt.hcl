include "root" {
  path = find_in_parent_folders()
}

locals {
  env = read_terragrunt_config("env.hcl").locals
}

# Un seul module racine par environnement, qui assemble les trois clouds.
terraform {
  source = "../../stack"
}

inputs = {
  environment             = local.env.environment
  vpc_cidr                = "10.41.0.0/16"
  availability_zones      = ["eu-west-3a", "eu-west-3b"]
  dbt_image               = "ghcr.io/mckevin-s/orderflow-dbt:latest"
  billing_image           = "ghcr.io/mckevin-s/billing-adapter:latest"
  kafka_bootstrap_servers = "kafka.staging.orderflow.internal:9092"
  gcp_project             = local.env.gcp_project
}
