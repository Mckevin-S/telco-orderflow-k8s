package com.mckevin.orderflow.order.adapter.in.messaging;

import com.mckevin.orderflow.order.adapter.in.SagaReplyType;
import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.domain.OrderId;

/** Message JSON du topic des réponses (contrat : docs/contracts/saga-messages.md). */
public record SagaReplyMessage(String messageId, String orderId, SagaReplyType type,
                               String lineId, String invoiceId, String reason) {

    public SagaReply toReply() {
        return type.toReply(OrderId.of(orderId), lineId, invoiceId, reason);
    }
}
