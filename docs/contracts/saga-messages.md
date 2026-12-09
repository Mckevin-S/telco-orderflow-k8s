# Contrat des messages de la saga

Encodage JSON UTF-8. Clé Kafka = identifiant de commande (`orderId`), ce qui garantit l'ordre par commande.
Livraison « au moins une fois » : chaque consommateur déduplique sur `messageId`.

## Topic `orderflow.saga.commands` (order-service → participants)

En-tête Kafka `commandType` = valeur du champ `commandType`.

| commandType | Champs | Participant |
|---|---|---|
| `CheckEligibility` | orderId, offerCode, street, postalCode, city | billing-adapter (simulateur d'éligibilité) puis legacy (lot 3) |
| `ProvisionLine` | orderId, offerCode, street, postalCode, city | billing-adapter (provisioning simulé) |
| `BillCustomer` | orderId, customerId, offerCode, lineId | billing-adapter (facturation) |
| `DeprovisionLine` | orderId, lineId | billing-adapter (compensation) |

Champs communs : `messageId` (UUID), `occurredAt` (ISO 8601).

```json
{"messageId":"9b0e…","commandType":"BillCustomer","orderId":"5f1c…","customerId":"CUST-42",
 "offerCode":"FIBRE-2G","lineId":"LINE-000123","occurredAt":"2026-12-09T08:00:00Z"}
```

## Topic `orderflow.saga.replies` (participants → order-service)

| type | Champs spécifiques |
|---|---|
| `ELIGIBILITY_CONFIRMED` | — |
| `ELIGIBILITY_REFUSED` | reason |
| `LINE_PROVISIONED` | lineId |
| `PROVISIONING_FAILED` | reason |
| `CUSTOMER_BILLED` | invoiceId |
| `BILLING_FAILED` | reason |
| `LINE_DEPROVISIONED` | — |

Champs communs : `messageId`, `orderId`, `type`.

## Topic `orderflow.saga.replies.DLT`

Réponses en erreur métier ou illisibles (transition impossible, commande inconnue, JSON invalide), mises de côté
sans bloquer la partition. À analyser avec `orderctl dlt` (lot 6) ou Kafka UI.
