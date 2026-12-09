package com.mckevin.orderflow.order.domain;

import java.util.regex.Pattern;

/** Adresse d'installation de la ligne (France métropolitaine et DOM). */
public record InstallationAddress(String street, String postalCode, String city) {

    private static final Pattern POSTAL_CODE = Pattern.compile("\\d{5}");

    public InstallationAddress {
        if (street == null || street.isBlank()) {
            throw new IllegalArgumentException("La rue est obligatoire");
        }
        if (postalCode == null || !POSTAL_CODE.matcher(postalCode).matches()) {
            throw new IllegalArgumentException("Le code postal doit contenir 5 chiffres : " + postalCode);
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("La ville est obligatoire");
        }
        street = street.trim();
        city = city.trim();
    }
}
