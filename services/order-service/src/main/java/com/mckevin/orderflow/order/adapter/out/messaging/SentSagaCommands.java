package com.mckevin.orderflow.order.adapter.out.messaging;

import com.mckevin.orderflow.order.domain.OrderId;

import java.util.List;

/** Lecture des commandes de saga émises pour une commande (affichage back-office, diagnostic). */
public interface SentSagaCommands {

    List<String> typesFor(OrderId orderId);
}
