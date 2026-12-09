package com.mckevin.orderflow.order.adapter.in.web;

import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.domain.OrderId;
import jakarta.validation.constraints.NotNull;

/** Réponse de participant reçue par l'API (simulation avant l'arrivée de Kafka). */
public record SagaReplyRequest(@NotNull Type type, String lineId, String invoiceId, String reason) {

    public enum Type {
        ELIGIBILITY_CONFIRMED, ELIGIBILITY_REFUSED,
        LINE_PROVISIONED, PROVISIONING_FAILED,
        CUSTOMER_BILLED, BILLING_FAILED,
        LINE_DEPROVISIONED
    }

    SagaReply toReply(OrderId orderId) {
        return switch (type) {
            case ELIGIBILITY_CONFIRMED -> new SagaReply.EligibilityConfirmed(orderId);
            case ELIGIBILITY_REFUSED -> new SagaReply.EligibilityRefused(orderId, reason);
            case LINE_PROVISIONED -> new SagaReply.LineProvisioned(orderId, lineId);
            case PROVISIONING_FAILED -> new SagaReply.ProvisioningFailed(orderId, reason);
            case CUSTOMER_BILLED -> new SagaReply.CustomerBilled(orderId, invoiceId);
            case BILLING_FAILED -> new SagaReply.BillingFailed(orderId, reason);
            case LINE_DEPROVISIONED -> new SagaReply.LineDeprovisioned(orderId);
        };
    }
}
