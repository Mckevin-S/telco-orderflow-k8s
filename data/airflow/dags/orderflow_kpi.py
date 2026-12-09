"""DAG nocturne des KPI OrderFlow : contrôle qualité SQL, transformation dbt, contrôle de fraîcheur, export.

En production, dbt tourne dans une tâche ECS Fargate (module Terraform aws-platform) ; en local, dans le conteneur
Airflow. La variable Airflow `orderflow_env` choisit le mode.
"""
from __future__ import annotations

from datetime import datetime, timedelta

from airflow import DAG
from airflow.models import Variable
from airflow.operators.bash import BashOperator
from airflow.operators.python import BranchPythonOperator, PythonOperator
from airflow.providers.amazon.aws.operators.ecs import EcsRunTaskOperator

DBT_DIR = "/opt/orderflow/data/dbt"

DEFAULT_ARGS = {
    "owner": "equipe-data",
    "retries": 2,
    "retry_delay": timedelta(minutes=5),
    "email_on_failure": True,
}


def choose_runtime(**_) -> str:
    return "dbt_build_ecs" if Variable.get("orderflow_env", default_var="local") in ("staging", "prod") else "dbt_build_local"


def check_freshness(**context) -> None:
    """Échoue si aucun événement de saga n'est arrivé depuis 26 h (alimentation Kafka → lakehouse en panne)."""
    import duckdb

    con = duckdb.connect(f"{DBT_DIR}/target/orderflow.duckdb", read_only=True)
    latest = con.execute("select max(occurred_at) from main.stg_saga_events").fetchone()[0]
    if latest is None or context["data_interval_end"].replace(tzinfo=None) - latest > timedelta(hours=26):
        raise ValueError(f"Données de saga trop anciennes : dernier événement {latest}")


with DAG(
    dag_id="orderflow_kpi",
    description="KPI quotidiens de commande et FinOps",
    schedule="0 4 * * *",
    start_date=datetime(2026, 12, 1),
    catchup=False,
    default_args=DEFAULT_ARGS,
    tags=["orderflow", "dbt", "finops"],
) as dag:
    lint = BashOperator(task_id="sqlfluff_lint", bash_command=f"cd {DBT_DIR} && sqlfluff lint models")

    runtime = BranchPythonOperator(task_id="choisir_l_environnement", python_callable=choose_runtime)

    dbt_local = BashOperator(
        task_id="dbt_build_local",
        bash_command=f"cd {DBT_DIR} && dbt build --profiles-dir . --target duckdb",
    )

    dbt_ecs = EcsRunTaskOperator(
        task_id="dbt_build_ecs",
        cluster="orderflow-{{ var.value.orderflow_env }}",
        task_definition="orderflow-{{ var.value.orderflow_env }}-dbt",
        launch_type="FARGATE",
        overrides={},
        network_configuration={"awsvpcConfiguration": {
            "subnets": "{{ var.json.orderflow_private_subnets }}",
            "assignPublicIp": "DISABLED",
        }},
        wait_for_completion=True,
    )

    freshness = PythonOperator(
        task_id="controle_fraicheur",
        python_callable=check_freshness,
        trigger_rule="none_failed_min_one_success",
    )

    export = BashOperator(
        task_id="export_kpi_s3",
        bash_command=(
            f"cd {DBT_DIR} && python -c \"import duckdb; duckdb.connect('target/orderflow.duckdb')"
            ".execute(\\\"copy main.kpi_daily_orders to 'target/kpi_daily_orders.parquet' (format parquet)\\\")\" "
            "&& aws s3 cp target/kpi_daily_orders.parquet "
            "s3://orderflow-{{ var.value.orderflow_env }}-kpi-exports/kpi_daily_orders/{{ ds }}.parquet"
        ),
    )

    lint >> runtime >> [dbt_local, dbt_ecs] >> freshness >> export
