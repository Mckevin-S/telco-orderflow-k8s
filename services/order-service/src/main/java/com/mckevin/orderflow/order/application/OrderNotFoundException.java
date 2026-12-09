package com.mckevin.orderflow.order.application;

import com.mckevin.orderflow.order.domain.OrderId;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(OrderId id) {
        super("Commande introuvable : " + id);
    }
}
