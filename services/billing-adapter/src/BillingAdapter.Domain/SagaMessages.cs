namespace BillingAdapter.Domain;

/// <summary>Commande de saga reçue d'order-service (contrat : docs/contracts/saga-messages.md).</summary>
public sealed record SagaCommandMessage(
    string MessageId,
    string CommandType,
    string OrderId,
    string? CustomerId,
    string? OfferCode,
    string? Street,
    string? PostalCode,
    string? City,
    string? LineId,
    DateTimeOffset OccurredAt);

/// <summary>Réponse renvoyée à order-service.</summary>
public sealed record SagaReplyMessage(
    string MessageId,
    string OrderId,
    string Type,
    string? LineId = null,
    string? InvoiceId = null,
    string? Reason = null);

public static class CommandTypes
{
    public const string CheckEligibility = "CheckEligibility";
    public const string ProvisionLine = "ProvisionLine";
    public const string BillCustomer = "BillCustomer";
    public const string DeprovisionLine = "DeprovisionLine";
}

public static class ReplyTypes
{
    public const string EligibilityConfirmed = "ELIGIBILITY_CONFIRMED";
    public const string EligibilityRefused = "ELIGIBILITY_REFUSED";
    public const string LineProvisioned = "LINE_PROVISIONED";
    public const string ProvisioningFailed = "PROVISIONING_FAILED";
    public const string CustomerBilled = "CUSTOMER_BILLED";
    public const string BillingFailed = "BILLING_FAILED";
    public const string LineDeprovisioned = "LINE_DEPROVISIONED";
}
