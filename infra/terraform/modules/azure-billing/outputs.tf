output "billing_url" {
  value = "https://${azurerm_linux_web_app.billing.default_hostname}"
}
