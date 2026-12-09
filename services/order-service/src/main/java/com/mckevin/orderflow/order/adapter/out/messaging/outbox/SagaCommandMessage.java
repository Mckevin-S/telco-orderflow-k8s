package com.mckevin.orderflow.order.adapter.out.messaging.outbox;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mckevin.orderflow.order.application.port.out.SagaCommand;

import java.time.Instant;
import java.util.UUID;

/** Message JSON du topic des commandes (contrat : docs/contracts/saga-messages.md). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SagaCommandMessage(String messageId, String commandType, String orderId,
                                 String customerId, String offerCode,
                                 String street, String postalCode, String city,
                                 String lineId, Instant occurredAt) {

    public static SagaCommandMessage from(SagaCommand command, Instant now) {
        String id = UUID.randomUUID().toString();
        String type = command.getClass().getSimpleName();
        String orderId = command.orderId().toString();
        return switch (command) {
            case SagaCommand.CheckEligibility c -> new SagaCommandMessage(id, type, orderId, null,
                    c.offerCode().value(), c.address().street(), c.address().postalCode(), c.address().city(), null, now);
            case SagaCommand.ProvisionLine c -> new SagaCommandMessage(id, type, orderId, null,
                    c.offerCode().value(), c.address().street(), c.address().postalCode(), c.address().city(), null, now);
            case SagaCommand.BillCustomer c -> new SagaCommandMessage(id, type, orderId, c.customerId().value(),
                    c.offerCode().value(), null, null, null, c.lineId().value(), now);
            case SagaCommand.DeprovisionLine c -> new SagaCommandMessage(id, type, orderId, null,
                    null, null, null, null, c.lineId().value(), now);
        };
    }
}
