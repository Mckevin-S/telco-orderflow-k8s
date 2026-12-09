using BillingAdapter.Api.Persistence;
using Confluent.Kafka;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Options;

namespace BillingAdapter.Api.Messaging;

/// <summary>Publie les réponses en attente de l'outbox (clé = id de commande).</summary>
public sealed class OutboxRelay(IServiceScopeFactory scopes, IOptions<KafkaOptions> options,
    TimeProvider clock, ILogger<OutboxRelay> logger) : BackgroundService
{
    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        var config = new ProducerConfig
        {
            BootstrapServers = options.Value.BootstrapServers,
            Acks = Acks.All,
            EnableIdempotence = true,
        };
        using var producer = new ProducerBuilder<string, string>(config).Build();

        while (!stoppingToken.IsCancellationRequested)
        {
            try
            {
                using var scope = scopes.CreateScope();
                var db = scope.ServiceProvider.GetRequiredService<BillingDbContext>();
                var pending = await db.Outbox.Where(o => o.PublishedAt == null)
                    .OrderBy(o => o.CreatedAt).Take(50).ToListAsync(stoppingToken);

                foreach (var entry in pending)
                {
                    await producer.ProduceAsync(options.Value.RepliesTopic,
                        new Message<string, string> { Key = entry.OrderId, Value = entry.Payload }, stoppingToken);
                    entry.PublishedAt = clock.GetUtcNow();
                }

                await db.SaveChangesAsync(stoppingToken);
            }
            catch (OperationCanceledException)
            {
                break;
            }
            catch (Exception e)
            {
                logger.LogWarning(e, "Publication de l'outbox différée");
            }

            await Task.Delay(TimeSpan.FromMilliseconds(500), stoppingToken);
        }
    }
}
