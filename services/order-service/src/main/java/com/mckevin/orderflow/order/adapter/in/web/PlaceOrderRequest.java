package com.mckevin.orderflow.order.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PlaceOrderRequest(
        @NotBlank String customerId,
        @NotBlank String offerCode,
        @NotBlank String street,
        @NotBlank @Pattern(regexp = "\\d{5}", message = "doit contenir 5 chiffres") String postalCode,
        @NotBlank String city) {
}
