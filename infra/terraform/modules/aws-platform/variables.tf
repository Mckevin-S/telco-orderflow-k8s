variable "environment" {
  description = "Nom de l'environnement (dev, staging, prod)"
  type        = string
  validation {
    condition     = contains(["dev", "staging", "prod"], var.environment)
    error_message = "environment doit valoir dev, staging ou prod."
  }
}

variable "vpc_cidr" {
  description = "Plage d'adresses du VPC"
  type        = string
  default     = "10.40.0.0/16"
}

variable "availability_zones" {
  description = "Zones de disponibilité utilisées (2 minimum pour la haute disponibilité)"
  type        = list(string)
}

variable "dbt_image" {
  description = "Image du job dbt (GHCR)"
  type        = string
}

variable "cost_center" {
  description = "Centre de coût, propagé en étiquette pour le suivi FinOps"
  type        = string
  default     = "orderflow"
}
