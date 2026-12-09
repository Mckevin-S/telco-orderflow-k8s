# ADR 0001 – Architecture hexagonale pour order-service

- Statut : accepté
- Date : 09/12/2026

## Contexte

Le back-office de commande doit migrer d'un middleware legacy vers des microservices sur Kubernetes.
Les transports (REST, Kafka) et la persistance (mémoire, puis PostgreSQL) vont changer d'un lot à l'autre ;
les règles de la saga, elles, doivent rester stables et testées.

## Décision

- `domain` : agrégat `Order` et objets valeur, en Java pur (aucune dépendance de framework).
- `application` : cas d'usage (`OrderSagaService`) et ports (`port.in`, `port.out`), sans Spring.
- `adapter` : REST entrant, persistance et messagerie sortantes ; seule couche qui connaît Spring.
- `config` : câblage des beans.

Les règles sont vérifiées automatiquement par ArchUnit (`HexagonalArchitectureTest`).

## Conséquences

- Le passage à Kafka (lot 2) et à PostgreSQL ne touche ni le domaine ni la saga.
- Le domaine se teste en millisecondes, sans contexte Spring.
- Un peu plus de code de mapping entre adaptateurs et domaine.
