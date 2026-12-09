namespace BillingAdapter.Api.Messaging;

public sealed class KafkaOptions
{
    public const string Section = "Kafka";

    public bool Enabled { get; init; }
    public string BootstrapServers { get; init; } = "localhost:9092";
    public string CommandsTopic { get; init; } = "orderflow.saga.commands";
    public string RepliesTopic { get; init; } = "orderflow.saga.replies";
    public string GroupId { get; init; } = "billing-adapter";
}
