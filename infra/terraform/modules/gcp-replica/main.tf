# Réplica hors AWS des exports KPI (résilience et réversibilité multi-cloud).
resource "google_storage_bucket" "kpi_replica" {
  name                        = "orderflow-${var.environment}-kpi-replica"
  project                     = var.project_id
  location                    = var.location
  uniform_bucket_level_access = true
  public_access_prevention    = "enforced"

  versioning {
    enabled = true
  }

  lifecycle_rule {
    condition {
      age = 365
    }
    action {
      type = "Delete"
    }
  }

  labels = {
    project     = "orderflow"
    environment = var.environment
  }
}

resource "google_service_account" "replicator" {
  project      = var.project_id
  account_id   = "orderflow-${var.environment}-replica"
  display_name = "Copie des exports KPI depuis AWS"
}

resource "google_storage_bucket_iam_member" "replicator_writer" {
  bucket = google_storage_bucket.kpi_replica.name
  role   = "roles/storage.objectCreator"
  member = "serviceAccount:${google_service_account.replicator.email}"
}
