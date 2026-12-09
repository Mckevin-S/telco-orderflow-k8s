package com.mckevin.orderflow.order.adapter.in.web;

import com.mckevin.orderflow.order.adapter.in.SagaReplyType;
import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.domain.OrderId;
import jakarta.validation.constraints.NotNull;

/** Réponse de participant reçue par l'API (simulation, utile en démo et en E2E). */
public record SagaReplyRequest(@NotNull SagaReplyType type, String lineId, String invoiceId, String reason) {

    SagaReply toReply(OrderId orderId) {
        return type.toReply(orderId, lineId, invoiceId, reason);
    }
}
