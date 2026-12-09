# Données : lakehouse de pilotage

```text
Kafka (événements de saga) ──▶ lakehouse (S3 / Snowflake) ──▶ dbt (staging → intermediate → marts) ──▶ KPI + FinOps
                                                               ▲
                                        Airflow : DAG orderflow_kpi (SQLFluff, dbt, fraîcheur, export)
```

| Modèle | Rôle |
|---|---|
| `stg_saga_events` | Transitions de saga dédupliquées (livraison « au moins une fois ») |
| `int_order_lifecycle` | Horodatage de chaque étape et état final par commande |
| `fct_orders` | Délais par étape, issue, revenu mensuel |
| `kpi_daily_orders` | Commandes passées, abouties, rejetées ; taux d'aboutissement ; délai p50/p95 |
| `kpi_finops_cost_per_order` | Coût de la plateforme par fournisseur et par commande aboutie |

Tests : unicité, non-nullité, valeurs acceptées, et deux règles métier (`tests/`) : une commande terminée a une
ligne ; aucun revenu n'est compté pour une commande non terminée.

```bash
cd data/dbt
pip install -r requirements.txt
sqlfluff lint models
dbt build --profiles-dir . --target duckdb      # local, sans compte cloud
dbt build --profiles-dir . --target snowflake   # production (variables SNOWFLAKE_*)
```
