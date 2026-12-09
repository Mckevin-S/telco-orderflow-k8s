package com.mckevin.orderflow.order.domain;

/** Identifiant de la première facture émise. */
public record InvoiceId(String value) {

    public InvoiceId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de facture est obligatoire");
        }
    }
}
