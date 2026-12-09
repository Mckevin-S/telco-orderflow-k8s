# telco-orderflow-k8s

Migration du back-office de commande d'offres télécom d'un middleware legacy vers des microservices
sur Kubernetes, avec une usine logicielle sécurisée, un outillage d'exploitation et un lakehouse de KPI.

> Projet personnel d'apprentissage réalisé par lots (Master 2 Architecture et Développement Logiciel, 3iL).
> **État actuel : lots 1 à 8 écrits.** Voir la colonne « Vérifié » : certaines briques n'ont pas encore pu être compilées ou testées.

## Lots

| Lot | Contenu | État |
|---|---|---|
| 1 | Saga de commande en TDD (order-service, architecture hexagonale) | en cours : code écrit, tests à exécuter |
| 2 | billing-adapter .NET 8, Kafka, PostgreSQL et outbox transactionnelle | à venir |
| 3 | Middleware legacy conteneurisé, passerelle *strangler fig*, Ansible/Vagrant | à venir |
| 4 | Back-office Angular et self-care React | à venir |
| 5 | Usine logicielle : GitHub Actions, GitLab CI, Jenkins, Azure Pipelines, SonarQube, SAST/DAST | à venir |
| 6 | Kubernetes, OpenShift, Argo Rollouts, orderctl (Go), Terraform/Terragrunt, CloudFormation | à venir |
| 7 | Assistant IA de runbooks, lakehouse dbt/Airflow | à venir |
| 8 | Observabilité, FinOps, Slurm, tests de charge k6 | à venir |

## Lot 1 – order-service

La saga orchestrée enchaîne **éligibilité → provisioning de la ligne → facturation**, et compense
(suppression de la ligne) quand la facturation échoue. Détails : [ADR 0002](docs/adr/0002-saga-orchestree.md).

```text
PENDING_ELIGIBILITY ──ok──▶ PENDING_PROVISIONING ──ok──▶ PENDING_BILLING ──ok──▶ COMPLETED
       │ ko / annulation           │ ko                         │ ko
       ▼                           ▼                            ▼
 REJECTED / CANCELLED          CANCELLED                    COMPENSATING ──ligne supprimée──▶ CANCELLED
```

### Architecture

```text
services/order-service/src/main/java/com/mckevin/orderflow/order/
├── domain/          Agrégat Order, objets valeur, machine à états (Java pur)
├── application/     OrderSagaService + ports in/out (sans Spring)
├── adapter/
│   ├── in/web/      API REST, Problem Details (RFC 9457)
│   └── out/         Persistance en mémoire, émetteur de commandes (journal) – remplacés au lot 2
└── config/          Câblage Spring
```

Les règles de dépendance sont vérifiées par ArchUnit ([ADR 0001](docs/adr/0001-architecture-hexagonale.md)).

### Prérequis

- JDK 21
- Maven 3.9 ou plus

### Lancer les tests

```bash
cd services/order-service
mvn verify
```

`mvn verify` exécute :

| Type | Classe ou fichier | Ce qui est vérifié |
|---|---|---|
| Unitaires | `OrderTest` | Transitions de l'agrégat, objets valeur |
| Unitaires | `OrderSagaServiceTest` | Orchestration, compensation, idempotence |
| BDD | `saga_commande.feature` (Cucumber, en français) | Scénarios métier de la saga |
| Architecture | `HexagonalArchitectureTest` (ArchUnit) | Domaine et application sans Spring |
| Intégration | `OrderControllerIT` (Spring Boot + MockMvc) | API REST de bout en bout |
| Couverture | JaCoCo | ≥ 90 % des lignes du domaine et de l'application |

### Démarrer le service

```bash
cd services/order-service
mvn spring-boot:run
```

Exemple de saga complète (port 8081) :

```bash
ID=$(curl -s -X POST localhost:8081/api/orders -H 'Content-Type: application/json' \
  -d '{"customerId":"CUST-42","offerCode":"FIBRE-2G","street":"12 rue des Lilas","postalCode":"87000","city":"Limoges"}' \
  | jq -r .id)

curl -s -X POST localhost:8081/api/orders/$ID/saga-replies -H 'Content-Type: application/json' -d '{"type":"ELIGIBILITY_CONFIRMED"}'
curl -s -X POST localhost:8081/api/orders/$ID/saga-replies -H 'Content-Type: application/json' -d '{"type":"LINE_PROVISIONED","lineId":"LINE-001"}'
curl -s -X POST localhost:8081/api/orders/$ID/saga-replies -H 'Content-Type: application/json' -d '{"type":"CUSTOMER_BILLED","invoiceId":"INV-001"}'
curl -s localhost:8081/api/orders/$ID
```

L'endpoint `/saga-replies` simule les participants tant que Kafka n'est pas branché (lot 2).

### API

| Méthode | Chemin | Rôle |
|---|---|---|
| POST | `/api/orders` | Passer une commande (201 + `Location`) |
| GET | `/api/orders/{id}` | Consulter une commande |
| POST | `/api/orders/{id}/cancel` | Annuler (avant éligibilité ; sinon 409) |
| POST | `/api/orders/{id}/saga-replies` | Simuler la réponse d'un participant |
| GET | `/api/orders/{id}/saga-commands` | Commandes de saga émises pour la commande |
| GET | `/actuator/health` | Sondes liveness / readiness |

## Méthode

- TDD : test rouge, code minimal, refactorisation.
- Git Flow : `main`, `develop`, `feature/lotN-…`, `release/x.y.z` ; Conventional Commits.
- Une pull request par lot, relue avant fusion dans `develop`.

## Limites connues (lot 1)

- Persistance en mémoire : les commandes sont perdues au redémarrage (PostgreSQL au lot 2).
- Pas encore de messagerie réelle : les commandes de saga sont journalisées (Kafka au lot 2).
- Pas encore d'atomicité entre sauvegarde et émission (outbox au lot 2).
