package com.mckevin.orderflow.order.domain;

/** Identifiant de la ligne créée par le provisioning. */
public record LineId(String value) {

    public LineId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de ligne est obligatoire");
        }
    }
}
