locals {
  name = "orderflow-${var.environment}"
  tags = { project = "orderflow", environment = var.environment, managed_by = "terraform" }
}

data "azurerm_client_config" "current" {}

resource "azurerm_resource_group" "this" {
  name     = "rg-${local.name}-billing"
  location = var.location
  tags     = local.tags
}

# La chaîne de connexion PostgreSQL vit dans Key Vault ; l'application la lit par identité managée.
resource "azurerm_key_vault" "this" {
  name                       = "kv-${replace(local.name, "-", "")}"
  location                   = azurerm_resource_group.this.location
  resource_group_name        = azurerm_resource_group.this.name
  tenant_id                  = data.azurerm_client_config.current.tenant_id
  sku_name                   = "standard"
  purge_protection_enabled   = true
  soft_delete_retention_days = 7
  enable_rbac_authorization  = true
  tags                       = local.tags
}

resource "azurerm_service_plan" "this" {
  name                = "asp-${local.name}-billing"
  location            = azurerm_resource_group.this.location
  resource_group_name = azurerm_resource_group.this.name
  os_type             = "Linux"
  sku_name            = var.environment == "prod" ? "P1v3" : "B1"
  tags                = local.tags
}

resource "azurerm_linux_web_app" "billing" {
  name                = "app-${local.name}-billing"
  location            = azurerm_resource_group.this.location
  resource_group_name = azurerm_resource_group.this.name
  service_plan_id     = azurerm_service_plan.this.id
  https_only          = true

  identity {
    type = "SystemAssigned"
  }

  site_config {
    always_on           = var.environment == "prod"
    health_check_path   = "/health"
    minimum_tls_version = "1.2"
    ftps_state          = "Disabled"
    application_stack {
      docker_image_name   = var.image
      docker_registry_url = "https://ghcr.io"
    }
  }

  app_settings = {
    WEBSITES_PORT                = "5080"
    Kafka__Enabled               = "true"
    Kafka__BootstrapServers      = var.kafka_bootstrap_servers
    ConnectionStrings__Billing   = "@Microsoft.KeyVault(VaultName=${azurerm_key_vault.this.name};SecretName=billing-connection-string)"
  }
  tags = local.tags
}

resource "azurerm_role_assignment" "billing_reads_secrets" {
  scope                = azurerm_key_vault.this.id
  role_definition_name = "Key Vault Secrets User"
  principal_id         = azurerm_linux_web_app.billing.identity[0].principal_id
}
