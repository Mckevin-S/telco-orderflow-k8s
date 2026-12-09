# Canary refusé par l'analyse

## Symptômes

Le Rollout `order-service` passe en `Degraded` : l'AnalysisRun `order-service-canary-check` a échoué
(code de sortie 2 d'`orderctl canary-check`).

## Diagnostic

1. `kubectl argo rollouts get rollout order-service -n orderflow` : étape et motif.
2. Relancer l'analyse à la main : `orderctl canary-check --window 10m` affiche le taux d'erreur et la latence p95.
3. Comparer les journaux des pods `track=canary` et `track=stable`.

## Remédiation

- Régression confirmée : `orderctl rollback` (le trafic revient à 100 % sur la version stable), puis ouvrir
  un ticket avec les métriques.
- Trafic insuffisant (motif « trafic insuffisant ») : prolonger la pause ou générer du trafic de test avec k6,
  puis `orderctl promote`.
