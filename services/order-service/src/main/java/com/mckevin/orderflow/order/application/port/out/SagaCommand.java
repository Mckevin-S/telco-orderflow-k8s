package com.mckevin.orderflow.order.application.port.out;

import com.mckevin.orderflow.order.domain.CustomerId;
import com.mckevin.orderflow.order.domain.InstallationAddress;
import com.mckevin.orderflow.order.domain.LineId;
import com.mckevin.orderflow.order.domain.OfferCode;
import com.mckevin.orderflow.order.domain.OrderId;

/** Commandes émises par l'orchestrateur, une par étape de la saga. */
public sealed interface SagaCommand {

    OrderId orderId();

    record CheckEligibility(OrderId orderId, OfferCode offerCode, InstallationAddress address)
            implements SagaCommand {
    }

    record ProvisionLine(OrderId orderId, OfferCode offerCode, InstallationAddress address)
            implements SagaCommand {
    }

    record BillCustomer(OrderId orderId, CustomerId customerId, OfferCode offerCode, LineId lineId)
            implements SagaCommand {
    }

    /** Compensation : supprimer la ligne créée quand la facturation échoue. */
    record DeprovisionLine(OrderId orderId, LineId lineId) implements SagaCommand {
    }
}
