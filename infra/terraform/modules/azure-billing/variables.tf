variable "environment" {
  type = string
}

variable "location" {
  type    = string
  default = "francecentral"
}

variable "image" {
  description = "Image du billing-adapter, ex. ghcr.io/mckevin-s/billing-adapter:<sha>"
  type        = string
}

variable "kafka_bootstrap_servers" {
  type = string
}
