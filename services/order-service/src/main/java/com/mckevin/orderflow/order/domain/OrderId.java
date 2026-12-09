package com.mckevin.orderflow.order.domain;

import java.util.Objects;
import java.util.UUID;

/** Identifiant technique d'une commande. */
public record OrderId(UUID value) {

    public OrderId {
        Objects.requireNonNull(value, "L'identifiant de commande est obligatoire");
    }

    public static OrderId generate() {
        return new OrderId(UUID.randomUUID());
    }

    public static OrderId of(String value) {
        return new OrderId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
