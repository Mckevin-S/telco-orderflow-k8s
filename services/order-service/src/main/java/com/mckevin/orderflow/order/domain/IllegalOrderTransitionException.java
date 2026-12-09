package com.mckevin.orderflow.order.domain;

/** Levée quand une transition n'est pas permise depuis l'état courant de la commande. */
public class IllegalOrderTransitionException extends RuntimeException {

    public IllegalOrderTransitionException(OrderId orderId, OrderStatus current, String action) {
        super("Commande %s : action « %s » impossible depuis l'état %s".formatted(orderId, action, current));
    }
}
