# Commande bloquée dans la saga

## Symptômes

Une commande reste plus de 15 minutes dans un état d'attente (`PENDING_ELIGIBILITY`, `PENDING_PROVISIONING`,
`PENDING_BILLING` ou `COMPENSATING`). L'alerte Grafana « Commandes en attente > 15 min » se déclenche.

## Diagnostic

1. Identifier le participant attendu : `orderctl order <id>` affiche l'étape en attente.
2. Vérifier que la commande de saga a été publiée : `GET /api/orders/<id>/saga-commands` doit lister la commande
   de l'étape (par exemple `BillCustomer`). Si elle manque, la ligne d'outbox n'a pas été relayée :
   consulter la table `outbox_messages` (colonne `attempts`) et les journaux d'`OutboxRelay`.
3. Vérifier le retard du consommateur billing-adapter : `kafka-consumer-groups --describe --group billing-adapter`.
4. Chercher la réponse dans le topic `orderflow.saga.replies.DLT` (voir le runbook « Réponses en DLT »).

## Remédiation

- Participant redémarré et rattrapé : aucune action, la saga reprend seule (messages rejoués, inbox idempotente).
- Participant durablement indisponible : forcer la réponse depuis le back-office (« Forcer une réponse de
  participant »), après accord du responsable métier. L'action est tracée dans l'historique.
- Ne jamais modifier l'état directement en base : l'outbox ne serait pas alimentée.
