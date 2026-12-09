# Réponses de saga en DLT

## Symptômes

Le topic `orderflow.saga.replies.DLT` reçoit des messages. Alerte « DLT non vide ».

## Causes fréquentes

- `IllegalOrderTransitionException` : réponse arrivée pour une étape que la commande n'attend pas
  (bug du participant ou rejeu manuel erroné).
- `OrderNotFoundException` : identifiant de commande inconnu (environnement mélangé, purge de données).
- JSON invalide : changement de contrat non coordonné (voir `docs/contracts/saga-messages.md`).

## Remédiation

1. Lire le message et l'en-tête `kafka_dlt-exception-message`.
2. Corriger la cause (contrat, participant), puis rejouer le message vers `orderflow.saga.replies`.
3. Un doublon légitime n'arrive jamais en DLT : il est ignoré (`IGNORED_DUPLICATE`).
