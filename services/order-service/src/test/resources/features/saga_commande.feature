# language: fr
Fonctionnalité: Saga de commande d'une offre télécom
  En tant que conseiller du back-office
  Je veux que chaque commande passe par l'éligibilité, le provisioning et la facturation
  Afin que l'abonné ne soit jamais facturé sans ligne, ni ne garde une ligne non facturée

  Contexte:
    Étant donné une commande de l'offre "FIBRE-2G" pour le client "CUST-42" au code postal "87000"

  Scénario: Commande menée à son terme
    Quand l'éligibilité est confirmée
    Et la ligne "LINE-001" est provisionnée
    Et le client est facturé avec la facture "INV-001"
    Alors la commande est à l'état "COMPLETED"
    Et les commandes émises sont "CheckEligibility, ProvisionLine, BillCustomer"

  Scénario: Adresse non éligible
    Quand l'éligibilité est refusée pour le motif "Hors zone fibre"
    Alors la commande est à l'état "REJECTED"
    Et les commandes émises sont "CheckEligibility"

  Scénario: Échec de facturation compensé par la suppression de la ligne
    Quand l'éligibilité est confirmée
    Et la ligne "LINE-001" est provisionnée
    Et la facturation échoue pour le motif "Mandat SEPA invalide"
    Alors la commande est à l'état "COMPENSATING"
    Et la dernière commande émise demande la suppression de la ligne "LINE-001"
    Quand la ligne est supprimée
    Alors la commande est à l'état "CANCELLED"

  Scénario: Réponse reçue deux fois
    Quand l'éligibilité est confirmée
    Et l'éligibilité est confirmée
    Alors la commande est à l'état "PENDING_PROVISIONING"
    Et les commandes émises sont "CheckEligibility, ProvisionLine"
