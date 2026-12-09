# ADR 0002 – Saga orchestrée pour la prise de commande

- Statut : accepté
- Date : 09/12/2026

## Contexte

Une commande d'offre télécom traverse trois systèmes : éligibilité, provisioning de la ligne et facturation.
Aucune transaction distribuée n'est possible entre eux. Règle métier : un abonné ne doit jamais être facturé
sans ligne, ni garder une ligne non facturée.

## Décision

Saga **orchestrée** par order-service :

| État courant | Réponse reçue | Nouvel état | Commande émise |
|---|---|---|---|
| — | (création) | PENDING_ELIGIBILITY | CheckEligibility |
| PENDING_ELIGIBILITY | EligibilityConfirmed | PENDING_PROVISIONING | ProvisionLine |
| PENDING_ELIGIBILITY | EligibilityRefused | REJECTED | — |
| PENDING_PROVISIONING | LineProvisioned | PENDING_BILLING | BillCustomer |
| PENDING_PROVISIONING | ProvisioningFailed | CANCELLED | — |
| PENDING_BILLING | CustomerBilled | COMPLETED | — |
| PENDING_BILLING | BillingFailed | COMPENSATING | DeprovisionLine (compensation) |
| COMPENSATING | LineDeprovisioned | CANCELLED | — |

**Idempotence** : les messages seront livrés « au moins une fois » (Kafka). Une réponse dont l'étape est
déjà dépassée est ignorée (`IGNORED_DUPLICATE`) sans réémettre de commande ; une réponse qui arrive avant
son étape est refusée (`IllegalOrderTransitionException`, HTTP 409).

**Annulation client** : possible uniquement avant la confirmation d'éligibilité, tant qu'aucune
ressource n'a été réservée chez les participants.

## Conséquences

- L'état de la saga est lisible à un seul endroit (`Order.history`).
- Au lot 2, la sauvegarde de l'état et l'émission de la commande devront être atomiques :
  outbox transactionnelle dans PostgreSQL.
