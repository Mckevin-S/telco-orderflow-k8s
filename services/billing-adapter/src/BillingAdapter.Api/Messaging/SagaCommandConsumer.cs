using System.Text.Json;
using BillingAdapter.Api.Application;
using BillingAdapter.Domain;
using Confluent.Kafka;
using Microsoft.Extensions.Options;

namespace BillingAdapter.Api.Messaging;

/// <summary>Consomme les commandes de saga ; l'offset n'est validé qu'après la transaction.</summary>
public sealed class SagaCommandConsumer(IServiceScopeFactory scopes, IOptions<KafkaOptions> options,
    ILogger<SagaCommandConsumer> logger) : BackgroundService
{
    protected override Task ExecuteAsync(CancellationToken stoppingToken) =>
        Task.Run(() => ConsumeLoop(stoppingToken), stoppingToken);

    private async Task ConsumeLoop(CancellationToken ct)
    {
        var config = new ConsumerConfig
        {
            BootstrapServers = options.Value.BootstrapServers,
            GroupId = options.Value.GroupId,
            AutoOffsetReset = AutoOffsetReset.Earliest,
            EnableAutoCommit = false,
        };
        using var consumer = new ConsumerBuilder<string, string>(config).Build();
        consumer.Subscribe(options.Value.CommandsTopic);

        while (!ct.IsCancellationRequested)
        {
            try
            {
                var result = consumer.Consume(ct);
                var command = JsonSerializer.Deserialize<SagaCommandMessage>(result.Message.Value,
                    SagaCommandHandler.Json);
                if (command is null)
                {
                    logger.LogWarning("Message vide ignoré à l'offset {Offset}", result.TopicPartitionOffset);
                }
                else
                {
                    using var scope = scopes.CreateScope();
                    var handler = scope.ServiceProvider.GetRequiredService<SagaCommandHandler>();
                    await handler.HandleAsync(command, ct);
                }

                consumer.Commit(result);
            }
            catch (OperationCanceledException)
            {
                break;
            }
            catch (Exception e) when (e is JsonException or ArgumentException)
            {
                logger.LogError(e, "Commande invalide ignorée");
            }
            catch (Exception e)
            {
                logger.LogError(e, "Erreur technique, nouvelle tentative dans 2 s");
                await Task.Delay(TimeSpan.FromSeconds(2), ct);
            }
        }

        consumer.Close();
    }
}
