"""Vérifie que le DAG se charge et que ses dépendances sont celles attendues (ignoré sans Airflow)."""
import pytest

airflow = pytest.importorskip("airflow")
from airflow.models import DagBag  # noqa: E402


def test_le_dag_se_charge_sans_erreur():
    bag = DagBag(dag_folder="data/airflow/dags", include_examples=False)
    assert bag.import_errors == {}
    dag = bag.get_dag("orderflow_kpi")
    assert dag is not None
    assert dag.get_task("sqlfluff_lint").downstream_task_ids == {"choisir_l_environnement"}
    assert dag.get_task("controle_fraicheur").downstream_task_ids == {"export_kpi_s3"}
