#language: fr
Fonctionnalité: Facturation et provisioning simulés pour la saga de commande
  Afin de tester la saga sans les vrais systèmes de l'opérateur
  En tant qu'équipe order-service
  Je veux un participant qui répond comme eux, avec des règles prévisibles

  Scénario: Une adresse en zone fibre est éligible
    Étant donné la zone fibre ouverte dans le département "87"
    Quand je reçois "CheckEligibility" pour l'offre "FIBRE-2G" au code postal "87000"
    Alors je réponds "ELIGIBILITY_CONFIRMED"

  Scénario: Un client au mandat SEPA invalide n'est pas facturé
    Étant donné la zone fibre ouverte dans le département "87"
    Quand je reçois "BillCustomer" pour le client "BLOCKED-1" et l'offre "FIBRE-2G"
    Alors je réponds "BILLING_FAILED" avec le motif "Mandat SEPA invalide"

  Plan du scénario: Montant facturé selon l'offre
    Étant donné la zone fibre ouverte dans le département "87"
    Quand je reçois "BillCustomer" pour le client "CUST-42" et l'offre "<offre>"
    Alors je réponds "CUSTOMER_BILLED"
    Et le montant facturé est de <centimes> centimes

    Exemples:
      | offre        | centimes |
      | FIBRE-500M   | 2999     |
      | FIBRE-2G     | 3999     |
      | MOBILE-100GO | 1599     |
