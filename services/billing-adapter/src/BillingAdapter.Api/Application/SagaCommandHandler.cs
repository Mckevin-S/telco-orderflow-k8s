using System.Text.Json;
using BillingAdapter.Api.Persistence;
using BillingAdapter.Domain;
using Microsoft.EntityFrameworkCore;

namespace BillingAdapter.Api.Application;

public enum HandlingResult
{
    Processed,
    Duplicate,
}

/// <summary>
/// Traite une commande de saga de façon idempotente : inbox (déduplication), effets métier
/// et réponse dans l'outbox sont enregistrés dans une seule transaction.
/// </summary>
public sealed class SagaCommandHandler(BillingDbContext db, ParticipantSimulator simulator, TimeProvider clock,
    ILogger<SagaCommandHandler> logger)
{
    public static readonly JsonSerializerOptions Json = new(JsonSerializerDefaults.Web);

    public async Task<HandlingResult> HandleAsync(SagaCommandMessage command, CancellationToken ct = default)
    {
        if (await db.ProcessedMessages.AnyAsync(m => m.MessageId == command.MessageId, ct))
        {
            logger.LogInformation("Message {MessageId} déjà traité : ignoré", command.MessageId);
            return HandlingResult.Duplicate;
        }

        var now = clock.GetUtcNow();
        var outcome = simulator.Handle(command);

        await using var tx = db.Database.IsRelational()
            ? await db.Database.BeginTransactionAsync(ct)
            : null;

        if (outcome.Line is { } line)
        {
            db.Lines.Add(new LineEntity
            {
                LineId = line.LineId, OrderId = line.OrderId, OfferCode = line.OfferCode,
                Active = true, CreatedAt = now,
            });
        }

        if (outcome.Invoice is { } invoice)
        {
            db.Invoices.Add(new InvoiceEntity
            {
                InvoiceId = invoice.InvoiceId, OrderId = invoice.OrderId, CustomerId = invoice.CustomerId,
                OfferCode = invoice.OfferCode, LineId = invoice.LineId, AmountCents = invoice.AmountCents,
                IssuedAt = now,
            });
        }

        if (outcome.DeprovisionedLineId is { } deprovisioned)
        {
            var existing = await db.Lines.SingleOrDefaultAsync(l => l.LineId == deprovisioned, ct);
            if (existing is not null)
            {
                existing.Active = false;
                existing.DeprovisionedAt = now;
            }
        }

        db.Outbox.Add(new OutboxEntry
        {
            Id = Guid.NewGuid(),
            OrderId = command.OrderId,
            Payload = JsonSerializer.Serialize(outcome.Reply, Json),
            CreatedAt = now,
        });
        db.ProcessedMessages.Add(new ProcessedMessage { MessageId = command.MessageId, ProcessedAt = now });

        await db.SaveChangesAsync(ct);
        if (tx is not null)
        {
            await tx.CommitAsync(ct);
        }

        logger.LogInformation("Commande {Type} de {OrderId} traitée : {Reply}",
            command.CommandType, command.OrderId, outcome.Reply.Type);
        return HandlingResult.Processed;
    }
}
