using Microsoft.EntityFrameworkCore;

namespace BillingAdapter.Api.Persistence;

public sealed class BillingDbContext(DbContextOptions<BillingDbContext> options) : DbContext(options)
{
    public DbSet<InvoiceEntity> Invoices => Set<InvoiceEntity>();
    public DbSet<LineEntity> Lines => Set<LineEntity>();
    public DbSet<ProcessedMessage> ProcessedMessages => Set<ProcessedMessage>();
    public DbSet<OutboxEntry> Outbox => Set<OutboxEntry>();

    protected override void OnModelCreating(ModelBuilder model)
    {
        model.Entity<InvoiceEntity>(e =>
        {
            e.ToTable("invoices");
            e.HasKey(x => x.InvoiceId);
            e.HasIndex(x => x.OrderId).IsUnique();
        });
        model.Entity<LineEntity>(e =>
        {
            e.ToTable("lines");
            e.HasKey(x => x.LineId);
            e.HasIndex(x => x.OrderId);
        });
        model.Entity<ProcessedMessage>(e =>
        {
            e.ToTable("processed_messages");
            e.HasKey(x => x.MessageId);
        });
        model.Entity<OutboxEntry>(e =>
        {
            e.ToTable("outbox_messages");
            e.HasKey(x => x.Id);
            e.HasIndex(x => x.CreatedAt);
        });
    }
}

public sealed class InvoiceEntity
{
    public required string InvoiceId { get; init; }
    public required string OrderId { get; init; }
    public required string CustomerId { get; init; }
    public required string OfferCode { get; init; }
    public required string LineId { get; init; }
    public long AmountCents { get; init; }
    public DateTimeOffset IssuedAt { get; init; }
}

public sealed class LineEntity
{
    public required string LineId { get; init; }
    public required string OrderId { get; init; }
    public required string OfferCode { get; init; }
    public bool Active { get; set; }
    public DateTimeOffset CreatedAt { get; init; }
    public DateTimeOffset? DeprovisionedAt { get; set; }
}

/// <summary>Inbox : messages déjà traités, pour ignorer les redélivrances Kafka.</summary>
public sealed class ProcessedMessage
{
    public required string MessageId { get; init; }
    public DateTimeOffset ProcessedAt { get; init; }
}

/// <summary>Outbox : réponses à publier, écrites dans la même transaction que les effets métier.</summary>
public sealed class OutboxEntry
{
    public Guid Id { get; init; }
    public required string OrderId { get; init; }
    public required string Payload { get; init; }
    public DateTimeOffset CreatedAt { get; init; }
    public DateTimeOffset? PublishedAt { get; set; }
}
