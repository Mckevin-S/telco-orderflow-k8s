# billing-adapter (.NET 8)

Participant de la saga de commande : simule l'**éligibilité**, le **provisioning** et la **facturation**
d'un opérateur télécom, et répond à order-service par Kafka.

## Règles simulées (prévisibles pour les démos)

| Commande | Règle | Réponse |
|---|---|---|
| CheckEligibility | Fibre : département dans `Billing:FibreDepartments` ; mobile : partout | ELIGIBILITY_CONFIRMED / REFUSED |
| ProvisionLine | Offre contenant `OUTOFSTOCK` → échec | LINE_PROVISIONED / PROVISIONING_FAILED |
| BillCustomer | Client `BLOCKED-…` ou offre sans tarif → échec | CUSTOMER_BILLED / BILLING_FAILED |
| DeprovisionLine | Désactive la ligne (compensation) | LINE_DEPROVISIONED |

## Fiabilité

- **Inbox** (`processed_messages`) : un message redélivré par Kafka n'est traité qu'une fois.
- **Outbox** (`outbox_messages`) : la réponse est écrite dans la même transaction que la facture ou la ligne,
  puis publiée par `OutboxRelay`.
- L'offset Kafka n'est validé qu'après la transaction.

## Lancer

```bash
dotnet test                                   # tests unitaires, API (WebApplicationFactory) et BDD Reqnroll
dotnet run --project src/BillingAdapter.Api   # base en mémoire, sans Kafka
```

Avec PostgreSQL et Kafka : `ConnectionStrings__Billing`, `Kafka__Enabled=true`, `Kafka__BootstrapServers`
(voir `docker-compose.yml` à la racine).

Démo sans Kafka :

```bash
curl -X POST localhost:5080/api/commands -H 'Content-Type: application/json' -d '{"messageId":"m1",
 "commandType":"BillCustomer","orderId":"o1","customerId":"CUST-42","offerCode":"FIBRE-2G","lineId":"LINE-1",
 "occurredAt":"2026-12-09T08:00:00Z"}'
```

## Structure

```text
src/BillingAdapter.Domain   Règles des participants (C# pur, sans dépendance)
src/BillingAdapter.Api      ASP.NET Core minimal API, EF Core (PostgreSQL / mémoire), Kafka, Prometheus
tests/…Domain.Tests         xUnit
tests/…Api.Tests            xUnit + EF InMemory + WebApplicationFactory
tests/…Specs                Reqnroll (Gherkin en français)
```
