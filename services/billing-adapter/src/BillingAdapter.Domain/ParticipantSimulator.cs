namespace BillingAdapter.Domain;

public interface IIdGenerator
{
    string NextMessageId();
    string NextLineId();
    string NextInvoiceId();
}

public sealed record IssuedInvoice(string InvoiceId, string OrderId, string CustomerId, string OfferCode,
    string LineId, long AmountCents);

public sealed record ProvisionedLine(string LineId, string OrderId, string OfferCode);

/// <summary>Effets d'une commande traitée : la réponse à renvoyer et ce qu'il faut enregistrer.</summary>
public sealed record ParticipantOutcome(
    SagaReplyMessage Reply,
    IssuedInvoice? Invoice = null,
    ProvisionedLine? Line = null,
    string? DeprovisionedLineId = null);

/// <summary>
/// Simule les systèmes en aval (éligibilité, provisioning, facturation). Règles déterministes,
/// faciles à piloter en démo :
/// - un code d'offre contenant « OUTOFSTOCK » fait échouer le provisioning ;
/// - un client dont la référence commence par « BLOCKED- » fait échouer la facturation.
/// </summary>
public sealed class ParticipantSimulator
{
    private readonly EligibilityPolicy _eligibility;
    private readonly PricingCatalog _pricing;
    private readonly IIdGenerator _ids;

    public ParticipantSimulator(EligibilityPolicy eligibility, PricingCatalog pricing, IIdGenerator ids)
    {
        _eligibility = eligibility;
        _pricing = pricing;
        _ids = ids;
    }

    public ParticipantOutcome Handle(SagaCommandMessage command)
    {
        ArgumentNullException.ThrowIfNull(command);
        return command.CommandType switch
        {
            CommandTypes.CheckEligibility => CheckEligibility(command),
            CommandTypes.ProvisionLine => Provision(command),
            CommandTypes.BillCustomer => Bill(command),
            CommandTypes.DeprovisionLine => Deprovision(command),
            _ => throw new ArgumentException($"Type de commande inconnu : {command.CommandType}", nameof(command)),
        };
    }

    private ParticipantOutcome CheckEligibility(SagaCommandMessage c)
    {
        var decision = _eligibility.Check(Required(c.OfferCode, "offerCode"), Required(c.PostalCode, "postalCode"));
        return decision.IsEligible
            ? new ParticipantOutcome(Reply(c, ReplyTypes.EligibilityConfirmed))
            : new ParticipantOutcome(Reply(c, ReplyTypes.EligibilityRefused, reason: decision.Reason));
    }

    private ParticipantOutcome Provision(SagaCommandMessage c)
    {
        var offer = Required(c.OfferCode, "offerCode");
        if (offer.Contains("OUTOFSTOCK", StringComparison.Ordinal))
        {
            return new ParticipantOutcome(Reply(c, ReplyTypes.ProvisioningFailed, reason: "Équipement indisponible"));
        }

        var lineId = _ids.NextLineId();
        return new ParticipantOutcome(
            Reply(c, ReplyTypes.LineProvisioned, lineId: lineId),
            Line: new ProvisionedLine(lineId, c.OrderId, offer));
    }

    private ParticipantOutcome Bill(SagaCommandMessage c)
    {
        var customer = Required(c.CustomerId, "customerId");
        var offer = Required(c.OfferCode, "offerCode");
        var lineId = Required(c.LineId, "lineId");

        if (customer.StartsWith("BLOCKED-", StringComparison.Ordinal))
        {
            return new ParticipantOutcome(Reply(c, ReplyTypes.BillingFailed, reason: "Mandat SEPA invalide"));
        }

        if (!_pricing.TryGetMonthlyPrice(offer, out var price))
        {
            return new ParticipantOutcome(Reply(c, ReplyTypes.BillingFailed, reason: $"Offre sans tarif : {offer}"));
        }

        var invoiceId = _ids.NextInvoiceId();
        return new ParticipantOutcome(
            Reply(c, ReplyTypes.CustomerBilled, invoiceId: invoiceId),
            Invoice: new IssuedInvoice(invoiceId, c.OrderId, customer, offer, lineId, price));
    }

    private ParticipantOutcome Deprovision(SagaCommandMessage c)
    {
        var lineId = Required(c.LineId, "lineId");
        return new ParticipantOutcome(Reply(c, ReplyTypes.LineDeprovisioned), DeprovisionedLineId: lineId);
    }

    private SagaReplyMessage Reply(SagaCommandMessage c, string type,
        string? lineId = null, string? invoiceId = null, string? reason = null) =>
        new(_ids.NextMessageId(), c.OrderId, type, lineId, invoiceId, reason);

    private static string Required(string? value, string field) =>
        string.IsNullOrWhiteSpace(value)
            ? throw new ArgumentException($"Champ obligatoire manquant : {field}")
            : value;
}
