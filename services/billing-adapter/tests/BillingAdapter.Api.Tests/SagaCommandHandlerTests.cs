using System.Text.Json;
using BillingAdapter.Api.Application;
using BillingAdapter.Api.Persistence;
using BillingAdapter.Domain;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging.Abstractions;

namespace BillingAdapter.Api.Tests;

public class SagaCommandHandlerTests
{
    private readonly BillingDbContext _db = new(new DbContextOptionsBuilder<BillingDbContext>()
        .UseInMemoryDatabase(Guid.NewGuid().ToString()).Options);

    private SagaCommandHandler Handler() => new(_db,
        new ParticipantSimulator(new EligibilityPolicy(["87"]), PricingCatalog.Default(), new RandomIdGenerator()),
        TimeProvider.System, NullLogger<SagaCommandHandler>.Instance);

    private static SagaCommandMessage Command(string messageId, string type, string? lineId = "LINE-1") =>
        new(messageId, type, "ORDER-1", "CUST-42", "FIBRE-2G", "12 rue des Lilas", "87000", "Limoges", lineId,
            DateTimeOffset.UtcNow);

    [Fact]
    public async Task Enregistre_la_facture_et_la_reponse_dans_l_outbox()
    {
        var result = await Handler().HandleAsync(Command("M1", CommandTypes.BillCustomer));

        Assert.Equal(HandlingResult.Processed, result);
        var invoice = await _db.Invoices.SingleAsync();
        Assert.Equal(3999, invoice.AmountCents);
        var reply = JsonSerializer.Deserialize<SagaReplyMessage>((await _db.Outbox.SingleAsync()).Payload,
            SagaCommandHandler.Json)!;
        Assert.Equal(ReplyTypes.CustomerBilled, reply.Type);
        Assert.Equal(invoice.InvoiceId, reply.InvoiceId);
    }

    [Fact]
    public async Task Ignore_un_message_redelivre_sans_dupliquer_la_facture()
    {
        await Handler().HandleAsync(Command("M1", CommandTypes.BillCustomer));

        var second = await Handler().HandleAsync(Command("M1", CommandTypes.BillCustomer));

        Assert.Equal(HandlingResult.Duplicate, second);
        Assert.Equal(1, await _db.Invoices.CountAsync());
        Assert.Equal(1, await _db.Outbox.CountAsync());
    }

    [Fact]
    public async Task Desactive_la_ligne_lors_de_la_compensation()
    {
        await Handler().HandleAsync(Command("M1", CommandTypes.ProvisionLine));
        var line = await _db.Lines.SingleAsync();

        await Handler().HandleAsync(Command("M2", CommandTypes.DeprovisionLine, lineId: line.LineId));

        var reloaded = await _db.Lines.SingleAsync();
        Assert.False(reloaded.Active);
        Assert.NotNull(reloaded.DeprovisionedAt);
        Assert.Equal(2, await _db.Outbox.CountAsync());
    }
}
