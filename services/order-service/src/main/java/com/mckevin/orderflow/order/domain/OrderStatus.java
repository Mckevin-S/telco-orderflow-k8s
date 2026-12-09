package com.mckevin.orderflow.order.domain;

/**
 * États de la saga de commande.
 *
 * <pre>
 * PENDING_ELIGIBILITY ──ok──▶ PENDING_PROVISIONING ──ok──▶ PENDING_BILLING ──ok──▶ COMPLETED
 *        │ ko / annulation          │ ko                        │ ko
 *        ▼                          ▼                           ▼
 *   REJECTED / CANCELLED         CANCELLED                  COMPENSATING ──déprovisionnée──▶ CANCELLED
 * </pre>
 */
public enum OrderStatus {
    PENDING_ELIGIBILITY(false),
    PENDING_PROVISIONING(false),
    PENDING_BILLING(false),
    COMPENSATING(false),
    COMPLETED(true),
    REJECTED(true),
    CANCELLED(true);

    private final boolean terminal;

    OrderStatus(boolean terminal) {
        this.terminal = terminal;
    }

    public boolean isTerminal() {
        return terminal;
    }
}
