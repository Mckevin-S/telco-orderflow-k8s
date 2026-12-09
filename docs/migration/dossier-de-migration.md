# Dossier de migration – du middleware legacy vers Kubernetes

## 1. Point de départ

| Élément | Legacy OMS 2.3.7 |
|---|---|
| Hébergement | VM Ubuntu unique (`infra/vagrant`, configurée par `infra/ansible`) |
| API | XML, formulaires `application/x-www-form-urlencoded` |
| Données | Fichier JSON, sans transaction ni accès concurrent |
| Éligibilité | Départements fibre codés en dur |
| Livraison | Copie manuelle du code sur la VM, redémarrage systemd |

Risques : point unique de défaillance, pas de tests automatisés à l'origine, données non transactionnelles.

## 2. Stratégie : strangler fig

La passerelle (`services/gateway`) devient le seul point d'entrée. Chaque fonctionnalité bascule
indépendamment en changeant sa cible dans le plan de migration (`orderflow.migration.routes`) :

| Fonctionnalité | Chemin public | Cible actuelle | Remplacée par |
|---|---|---|---|
| prise-de-commande | `/api/orders/**` | **NEW** | order-service (saga) |
| eligibilite | `/api/eligibility/**` | LEGACY | billing-adapter, après recette |
| recherche-historique | `/api/history/orders/**` | LEGACY | order-service, après reprise des données |

`GET /migration/routes` publie l'avancement (affiché dans le back-office).

## 3. Étapes

1. **Conteneuriser le legacy tel quel** (`legacy/middleware/Dockerfile`), sans toucher au code. ✅
2. **Placer la passerelle devant**, toutes routes en LEGACY : aucun changement visible. ✅
3. **Basculer la prise de commande** vers order-service. ✅ (configuration actuelle)
4. Basculer l'éligibilité après la recette de non-régression (mêmes scénarios rejoués sur les deux cibles).
5. Reprendre l'historique des commandes (script d'import JSON → PostgreSQL), basculer la recherche.
6. Arrêter la VM legacy ; garder l'image du legacy 3 mois pour un retour arrière.

## 4. Retour arrière

Chaque bascule est une ligne de configuration : remettre `target: LEGACY` et redéployer la ConfigMap
de la passerelle (Argo Rollouts, lot 6). Aucune donnée n'est supprimée côté legacy pendant la transition.

## 5. Plan de qualification

| Vérification | Outil | Critère |
|---|---|---|
| Non-régression fonctionnelle | Scénarios rejoués sur legacy et nouveau service | Mêmes décisions d'éligibilité et mêmes statuts |
| Contrats entre services | `docs/contracts/saga-messages.md`, tests d'intégration | Aucun champ obligatoire manquant |
| Performance | k6 (lot 8) | p95 < 300 ms à 50 requêtes/s sur la prise de commande |
| Sécurité | ZAP baseline, Trivy (lot 5) | Aucune alerte haute |
| Exploitation | Sondes liveness/readiness, tableaux Grafana (lot 8) | Alertes configurées avant bascule |
