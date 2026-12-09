# telco-orderflow-k8s

Migration du back-office de commande d'offres télécom d'un **middleware legacy sur VM** vers des
**microservices sur Kubernetes** (stratégie *strangler fig*), avec une usine logicielle sécurisée,
un outillage d'exploitation (CLI Go, assistant IA de runbooks) et un lakehouse de KPI et de coûts.

> Projet personnel d'apprentissage (Master 2 Architecture et Développement Logiciel, 3iL Ingénieurs).
> Le tableau « Vérification » dit précisément ce qui a été exécuté et ce qui reste à exécuter en CI.

## Architecture

```text
 Abonné ─▶ selfcare-web (React)      Conseiller ─▶ backoffice-web (Angular)
                 │                                      │
                 └──────────────▶ gateway (Spring Cloud Gateway, strangler fig) ◀── plan de migration
                                     │ NEW                         │ LEGACY
                                     ▼                             ▼
                         order-service (Java, saga)          legacy-oms (Node, XML, VM)
                          │  PostgreSQL + outbox
                          ▼
             Kafka orderflow.saga.commands / replies (+ DLT)
                          ▲
                          │  inbox + outbox
                 billing-adapter (.NET 8 : éligibilité, provisioning, facturation simulés)

 Exploitation : orderctl (Go) · runbook-assistant (Python + LLM local) · Prometheus/Grafana/ELK
 Données     : événements ─▶ dbt (DuckDB / Snowflake) ─▶ KPI + FinOps ─▶ prévision de capacité (Slurm)
 Plateforme  : Helm + Argo Rollouts (canary analysé par orderctl) · OpenShift · Terraform/Terragrunt AWS·Azure·GCP
```

## Composants

| Dossier | Rôle | Technologies |
|---|---|---|
| `services/order-service` | Prise de commande, saga orchestrée, outbox | Java 21, Spring Boot 3.4, architecture hexagonale, JPA, Flyway, Kafka |
| `services/billing-adapter` | Participant de la saga (éligibilité, provisioning, facturation) | .NET 8, EF Core, Confluent.Kafka, inbox/outbox |
| `services/gateway` | Routage legacy / nouveau service par fonctionnalité | Spring Cloud Gateway |
| `legacy/middleware` | Ancien OMS (XML, stockage fichier), conteneurisé tel quel | Node.js sans dépendance |
| `web/backoffice-web` | Suivi de saga, réponse forcée, avancement de la migration | Angular 19 |
| `web/selfcare-web` | Suivi de commande par l'abonné | React 19, Vite |
| `tools/orderctl` | Migration, état d'une commande, analyse canary, promote/rollback | Go (bibliothèque standard) |
| `ops/runbook-assistant` | Réponses sourcées à partir des runbooks | Python, BM25, Ollama (optionnel) |
| `data/dbt`, `data/airflow` | KPI quotidiens et FinOps, orchestration | dbt, DuckDB, Snowflake, Airflow |
| `hpc/` | Prévision de capacité en job batch | Python, Slurm |
| `deploy/` | Chart Helm, Rollout canary, NetworkPolicies, OpenShift | Helm, Argo Rollouts |
| `infra/` | VPC, ECS, S3, IAM, App Service, Key Vault, GCS ; VM legacy | Terraform, Terragrunt, CloudFormation, Ansible, Vagrant |
| `observability/` | Métriques, SLO, alertes, tableaux de bord, journaux | Prometheus, Grafana, ELK |

Documentation : [ADR](docs/adr), [contrat des messages](docs/contracts/saga-messages.md),
[dossier de migration](docs/migration/dossier-de-migration.md), [runbooks](docs/runbooks).

## Démarrer

```bash
cp .env.example .env
docker compose --profile core up -d --build                 # services, legacy, fronts, PostgreSQL, Kafka
docker compose --profile observabilite up -d                # Prometheus :9090, Grafana :3000, Kibana :5601
docker compose --profile ia up -d                           # assistant de runbooks :8095 + Ollama
docker compose --profile data run --rm dbt                  # KPI dans DuckDB
docker compose --profile hpc up -d && docker compose exec slurm sbatch /shared/slurm/capacity-forecast.sbatch
```

Back-office : http://localhost:4200 · Self-care : http://localhost:5174 · Passerelle : http://localhost:8080

## Lots

| Lot | Contenu | Branche |
|---|---|---|
| 1 | Saga de commande en TDD (order-service hexagonal) | `feature/lot1-saga-commande` |
| 2 | PostgreSQL, outbox, Kafka ; billing-adapter .NET | `feature/lot2-billing-dotnet` |
| 3 | Legacy conteneurisé, passerelle strangler fig, Ansible/Vagrant | `feature/lot3-legacy-strangler` |
| 4 | Back-office Angular, self-care React | `feature/lot4-fronts` |
| 5 | Usine logicielle : GitHub Actions, GitLab CI, Jenkins, Azure Pipelines, sécurité | `feature/lot5-usine-logicielle` |
| 6 | Kubernetes, OpenShift, Argo Rollouts, orderctl, IaC multi-cloud | `feature/lot6-k8s-openshift-canary` |
| 7 | Assistant IA de runbooks, lakehouse dbt/Airflow | `feature/lot7-ia-runbooks-data` |
| 8 | Observabilité, FinOps, Slurm, k6, Compose | `feature/lot8-observabilite-finops-hpc` |

## Vérification

Exécuté pendant le développement (environnement sans accès à Maven Central ni au SDK .NET) :

| Composant | Commande | Résultat |
|---|---|---|
| legacy-oms | `npm test` | 6 tests ✅ |
| selfcare-web | `npm test`, `tsc -b`, `npx playwright test` | 9 tests Vitest ✅, types ✅, 2 E2E ✅ |
| backoffice-web | `npm run test:ci`, `ng build`, `npx playwright test` | 6 tests Karma ✅ (84 % des lignes), build ✅, 2 E2E ✅ |
| orderctl | `go vet`, `go test -race -cover` | 4 paquets ✅ |
| runbook-assistant | `pytest` | 13 tests ✅ (94 %) |
| dbt | `dbt build --target duckdb`, `sqlfluff lint` | 26/26 ✅, lint ✅ |
| capacity-forecast | `python -m unittest` + exécution sur l'export dbt | 8 tests ✅ |
| CloudFormation | `cfn-lint` | ✅ |
| Terraform / Terragrunt | analyse syntaxique HCL (20 fichiers) | ✅ (`terraform validate` en CI) |
| Semgrep | règles du projet (`.semgrep.yml`) | 0 alerte ✅ |
| order-service | domaine + application compilés avec `javac` (Java 21), contrôles de comportement | ✅ partiel |

**Pas encore exécuté** (outil ou dépôt de paquets inaccessible ici) — la première CI GitHub le fera :
tests Maven d'order-service et de la passerelle (JUnit, Cucumber, ArchUnit, MockMvc, Testcontainers, JaCoCo),
`dotnet test` du billing-adapter, `helm lint`, `terraform validate`, builds Docker, `docker compose up`, k6,
chargement du DAG Airflow.

## Méthode

TDD, Clean Code, Conventional Commits, Git Flow (`main`, `develop`, `feature/lotN-…`), revue de code par lot,
architecture hexagonale vérifiée par ArchUnit, aucun secret dans le dépôt (`.env.example`, gitleaks).
