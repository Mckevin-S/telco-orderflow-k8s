variable "environment" { type = string }
variable "vpc_cidr" { type = string }
variable "availability_zones" { type = list(string) }
variable "dbt_image" { type = string }
variable "billing_image" { type = string }
variable "kafka_bootstrap_servers" { type = string }
variable "gcp_project" { type = string }

module "aws" {
  source             = "../modules/aws-platform"
  environment        = var.environment
  vpc_cidr           = var.vpc_cidr
  availability_zones = var.availability_zones
  dbt_image          = var.dbt_image
}

module "azure" {
  source                  = "../modules/azure-billing"
  environment             = var.environment
  image                   = var.billing_image
  kafka_bootstrap_servers = var.kafka_bootstrap_servers
}

module "gcp" {
  source      = "../modules/gcp-replica"
  environment = var.environment
  project_id  = var.gcp_project
}

output "kpi_exports_bucket" { value = module.aws.kpi_exports_bucket }
output "billing_url" { value = module.azure.billing_url }
output "kpi_replica_bucket" { value = module.gcp.bucket }
