package com.mckevin.orderflow.order.adapter.in;

import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.domain.OrderId;

/** Types de réponse acceptés par les adaptateurs entrants (REST de simulation et Kafka). */
public enum SagaReplyType {
    ELIGIBILITY_CONFIRMED, ELIGIBILITY_REFUSED,
    LINE_PROVISIONED, PROVISIONING_FAILED,
    CUSTOMER_BILLED, BILLING_FAILED,
    LINE_DEPROVISIONED;

    public SagaReply toReply(OrderId orderId, String lineId, String invoiceId, String reason) {
        return switch (this) {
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
