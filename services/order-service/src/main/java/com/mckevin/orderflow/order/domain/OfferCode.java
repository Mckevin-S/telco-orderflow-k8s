package com.mckevin.orderflow.order.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/** Code de l'offre commandée (ex. FIBRE-2G, MOBILE-100GO). */
public record OfferCode(String value) {

    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9-]{1,31}");

    public OfferCode {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Code d'offre invalide : " + value);
        }
    }

    public static OfferCode of(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Le code d'offre est obligatoire");
        }
        return new OfferCode(raw.trim().toUpperCase(Locale.ROOT));
    }
}
