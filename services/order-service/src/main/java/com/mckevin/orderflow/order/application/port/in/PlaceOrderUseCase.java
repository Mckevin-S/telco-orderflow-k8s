package com.mckevin.orderflow.order.application.port.in;

import com.mckevin.orderflow.order.domain.Order;

public interface PlaceOrderUseCase {

    /** Enregistre la commande et lance la saga par la vérification d'éligibilité. */
    Order place(PlaceOrderCommand command);

    record PlaceOrderCommand(String customerId, String offerCode,
                             String street, String postalCode, String city) {
    }
}
