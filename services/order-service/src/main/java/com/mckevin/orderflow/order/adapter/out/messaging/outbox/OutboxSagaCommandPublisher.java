package com.mckevin.orderflow.order.adapter.out.messaging.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mckevin.orderflow.order.adapter.out.messaging.SentSagaCommands;
import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;
import com.mckevin.orderflow.order.domain.OrderId;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Mode « platform » : la commande de saga est écrite dans l'outbox, dans la transaction
 * qui enregistre l'état de la commande. Le relais la publiera dans Kafka ensuite.
 */
@Component
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "platform")
public class OutboxSagaCommandPublisher implements SagaCommandPublisher, SentSagaCommands {

    private final OutboxRepository outbox;
    private final ObjectMapper json;
    private final Clock clock;

    public OutboxSagaCommandPublisher(OutboxRepository outbox, ObjectMapper json, Clock clock) {
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public void publish(SagaCommand command) {
        SagaCommandMessage message = SagaCommandMessage.from(command, clock.instant());
        try {
            outbox.save(new OutboxMessageEntity(UUID.fromString(message.messageId()), command.orderId().value(),
                    message.commandType(), json.writeValueAsString(message), message.occurredAt()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation impossible de " + command, e);
        }
    }

    @Override
    public List<String> typesFor(OrderId orderId) {
        return outbox.findByAggregateIdOrderByCreatedAt(orderId.value()).stream()
                .map(OutboxMessageEntity::getMessageType).toList();
    }
}
