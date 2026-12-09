package com.mckevin.orderflow.order.application.port.in;

import com.mckevin.orderflow.order.domain.OrderId;
import com.mckevin.orderflow.order.domain.OrderStatus;

/** Réponses envoyées par les participants de la saga (éligibilité, provisioning, facturation). */
public sealed interface SagaReply {

    OrderId orderId();

    /** État dans lequel la commande doit se trouver pour que cette réponse s'applique. */
    OrderStatus expectedStatus();

    record EligibilityConfirmed(OrderId orderId) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.PENDING_ELIGIBILITY; }
    }

    record EligibilityRefused(OrderId orderId, String reason) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.PENDING_ELIGIBILITY; }
    }

    record LineProvisioned(OrderId orderId, String lineId) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.PENDING_PROVISIONING; }
    }

    record ProvisioningFailed(OrderId orderId, String reason) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.PENDING_PROVISIONING; }
    }

    record CustomerBilled(OrderId orderId, String invoiceId) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.PENDING_BILLING; }
    }

    record BillingFailed(OrderId orderId, String reason) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.PENDING_BILLING; }
    }

    record LineDeprovisioned(OrderId orderId) implements SagaReply {
        public OrderStatus expectedStatus() { return OrderStatus.COMPENSATING; }
    }
}
