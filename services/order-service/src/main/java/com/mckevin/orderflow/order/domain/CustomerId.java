package com.mckevin.orderflow.order.domain;

/** Référence de l'abonné dans le système client. */
public record CustomerId(String value) {

    public CustomerId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("La référence client est obligatoire");
        }
        value = value.trim();
    }
}
