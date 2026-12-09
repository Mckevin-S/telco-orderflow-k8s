# Export KPI absent

## Symptômes

L'alarme CloudWatch « export-kpi-absent » se déclenche : aucun fichier écrit dans le bucket des exports
depuis 26 heures. Le tableau de bord de pilotage n'est plus à jour.

## Diagnostic

1. Airflow : ouvrir le DAG `orderflow_kpi`, repérer la tâche en échec.
2. Échec de `dbt_build` : lire les journaux CloudWatch `/orderflow/<env>/dbt`. Un test dbt en échec
   (par exemple `commandes_terminees_ont_une_ligne`) bloque volontairement la publication.
3. Échec de connexion Snowflake : vérifier le secret `orderflow-<env>/snowflake` dans Secrets Manager.

## Remédiation

Corriger la donnée ou le modèle, puis relancer la tâche dans Airflow (« Clear »). Ne pas désactiver un test dbt
pour débloquer l'export sans l'accord du responsable data.
