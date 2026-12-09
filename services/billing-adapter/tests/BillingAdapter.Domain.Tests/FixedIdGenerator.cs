using BillingAdapter.Domain;

namespace BillingAdapter.Domain.Tests;

public sealed class FixedIdGenerator : IIdGenerator
{
    private int _messages;

    public string NextMessageId() => $"MSG-{++_messages}";
    public string NextLineId() => "LINE-TEST";
    public string NextInvoiceId() => "INV-TEST";
}
