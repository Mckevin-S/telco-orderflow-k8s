using BillingAdapter.Api.Application;
using BillingAdapter.Api.Messaging;
using BillingAdapter.Api.Persistence;
using BillingAdapter.Domain;
using Microsoft.EntityFrameworkCore;
using Prometheus;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddDbContext<BillingDbContext>(options =>
{
    var connectionString = builder.Configuration.GetConnectionString("Billing");
    if (string.IsNullOrWhiteSpace(connectionString))
    {
        options.UseInMemoryDatabase("billing");
    }
    else
    {
        options.UseNpgsql(connectionString);
    }
});

builder.Services.AddSingleton(TimeProvider.System);
builder.Services.AddSingleton<IIdGenerator, RandomIdGenerator>();
builder.Services.AddSingleton(new EligibilityPolicy(
    builder.Configuration.GetSection("Billing:FibreDepartments").Get<string[]>() ?? ["75", "69", "87", "33", "44"]));
builder.Services.AddSingleton(PricingCatalog.Default());
builder.Services.AddSingleton<ParticipantSimulator>();
builder.Services.AddScoped<SagaCommandHandler>();

builder.Services.Configure<KafkaOptions>(builder.Configuration.GetSection(KafkaOptions.Section));
if (builder.Configuration.GetValue<bool>("Kafka:Enabled"))
{
    builder.Services.AddHostedService<SagaCommandConsumer>();
    builder.Services.AddHostedService<OutboxRelay>();
}

builder.Services.AddHealthChecks().AddDbContextCheck<BillingDbContext>();

var app = builder.Build();

using (var scope = app.Services.CreateScope())
{
    // Schéma créé au démarrage pour la démo ; des migrations EF versionnées le remplaceront en production.
    await scope.ServiceProvider.GetRequiredService<BillingDbContext>().Database.EnsureCreatedAsync();
}

app.UseHttpMetrics();
app.MapHealthChecks("/health");
app.MapMetrics();

app.MapGet("/api/invoices/{orderId}", async (string orderId, BillingDbContext db) =>
    await db.Invoices.SingleOrDefaultAsync(i => i.OrderId == orderId) is { } invoice
        ? Results.Ok(invoice)
        : Results.NotFound());

app.MapGet("/api/lines/{lineId}", async (string lineId, BillingDbContext db) =>
    await db.Lines.SingleOrDefaultAsync(l => l.LineId == lineId) is { } line
        ? Results.Ok(line)
        : Results.NotFound());

// Traitement d'une commande par HTTP : démo et tests sans Kafka.
app.MapPost("/api/commands", async (SagaCommandMessage command, SagaCommandHandler handler,
    BillingDbContext db, CancellationToken ct) =>
{
    try
    {
        var result = await handler.HandleAsync(command, ct);
        var reply = await db.Outbox.Where(o => o.OrderId == command.OrderId)
            .OrderByDescending(o => o.CreatedAt).Select(o => o.Payload).FirstAsync(ct);
        return Results.Ok(new { result = result.ToString(), reply = System.Text.Json.JsonDocument.Parse(reply) });
    }
    catch (ArgumentException e)
    {
        return Results.Problem(e.Message, statusCode: StatusCodes.Status400BadRequest);
    }
});

app.Run();

public partial class Program { }
