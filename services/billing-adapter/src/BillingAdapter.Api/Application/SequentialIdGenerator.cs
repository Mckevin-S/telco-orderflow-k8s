using BillingAdapter.Domain;

namespace BillingAdapter.Api.Application;

/// <summary>Identifiants lisibles pour la démo (LINE-xxxxxxxx, INV-xxxxxxxx).</summary>
public sealed class RandomIdGenerator : IIdGenerator
{
    public string NextMessageId() => Guid.NewGuid().ToString();
    public string NextLineId() => $"LINE-{Guid.NewGuid().ToString("N")[..8].ToUpperInvariant()}";
    public string NextInvoiceId() => $"INV-{Guid.NewGuid().ToString("N")[..8].ToUpperInvariant()}";
}
