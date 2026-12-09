# Basculer une fonctionnalité du legacy vers le nouveau service

## Prérequis

- Pipeline Jenkins de non-régression vert sur la fonctionnalité (aucune divergence legacy ↔ nouveau service).
- Tableaux Grafana et alertes en place pour le nouveau service.

## Procédure

1. Dans `deploy/helm/orderflow/values.yaml`, passer la route à `target: NEW`.
2. `helm upgrade orderflow deploy/helm/orderflow` : la passerelle redémarre (somme de contrôle des routes).
3. Vérifier : `orderctl migration` et l'en-tête `X-Migration-Target: NEW` sur une requête.
4. Surveiller 30 minutes le taux d'erreur de la passerelle.

## Retour arrière

Remettre `target: LEGACY` et refaire `helm upgrade`. Le legacy n'a perdu aucune donnée pendant la transition.
