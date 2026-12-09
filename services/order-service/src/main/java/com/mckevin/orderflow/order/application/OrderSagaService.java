package com.mckevin.orderflow.order.application;

import com.mckevin.orderflow.order.application.port.in.CancelOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.GetOrderQuery;
import com.mckevin.orderflow.order.application.port.in.HandleSagaReplyUseCase;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;
import com.mckevin.orderflow.order.domain.CustomerId;
import com.mckevin.orderflow.order.domain.InstallationAddress;
import com.mckevin.orderflow.order.domain.InvoiceId;
import com.mckevin.orderflow.order.domain.LineId;
import com.mckevin.orderflow.order.domain.OfferCode;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;

import java.time.Clock;
import java.util.Objects;

/**
 * Orchestrateur de la saga de commande : applique chaque réponse à l'agrégat,
 * puis émet la commande de l'étape suivante (ou de compensation).
 */
public class OrderSagaService implements PlaceOrderUseCase, HandleSagaReplyUseCase,
        CancelOrderUseCase, GetOrderQuery {

    private final OrderRepository orders;
    private final SagaCommandPublisher publisher;
    private final Clock clock;

    public OrderSagaService(OrderRepository orders, SagaCommandPublisher publisher, Clock clock) {
        this.orders = Objects.requireNonNull(orders);
        this.publisher = Objects.requireNonNull(publisher);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Order place(PlaceOrderCommand command) {
        Order order = Order.place(
                OrderId.generate(),
                new CustomerId(command.customerId()),
                OfferCode.of(command.offerCode()),
                new InstallationAddress(command.street(), command.postalCode(), command.city()),
                clock.instant());
        orders.save(order);
        publisher.publish(new SagaCommand.CheckEligibility(order.id(), order.offerCode(), order.address()));
        return order;
    }

    @Override
    public ReplyOutcome handle(SagaReply reply) {
        Order order = get(reply.orderId());
        if (isAlreadyHandled(order, reply)) {
            return ReplyOutcome.IGNORED_DUPLICATE;
        }
        apply(order, reply);
        orders.save(order);
        nextCommand(order).ifPresent(publisher::publish);
        return ReplyOutcome.APPLIED;
    }

    @Override
    public Order cancel(OrderId orderId) {
        Order order = get(orderId);
        order.cancelByCustomer();
        orders.save(order);
        return order;
    }

    @Override
    public Order get(OrderId orderId) {
        return orders.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    /** Une réponse dont l'étape est déjà dépassée est un doublon (livraison « au moins une fois »). */
    private static boolean isAlreadyHandled(Order order, SagaReply reply) {
        return order.status() != reply.expectedStatus() && order.history().contains(reply.expectedStatus());
    }

    private static void apply(Order order, SagaReply reply) {
        switch (reply) {
            case SagaReply.EligibilityConfirmed r -> order.confirmEligibility();
            case SagaReply.EligibilityRefused r -> order.refuseEligibility(r.reason());
            case SagaReply.LineProvisioned r -> order.markProvisioned(new LineId(r.lineId()));
            case SagaReply.ProvisioningFailed r -> order.failProvisioning(r.reason());
            case SagaReply.CustomerBilled r -> order.markBilled(new InvoiceId(r.invoiceId()));
            case SagaReply.BillingFailed r -> order.failBilling(r.reason());
            case SagaReply.LineDeprovisioned r -> order.markDeprovisioned();
        }
    }

    private static java.util.Optional<SagaCommand> nextCommand(Order order) {
        return java.util.Optional.ofNullable(switch (order.status()) {
            case PENDING_PROVISIONING -> new SagaCommand.ProvisionLine(order.id(), order.offerCode(), order.address());
            case PENDING_BILLING -> new SagaCommand.BillCustomer(
                    order.id(), order.customerId(), order.offerCode(), order.lineId().orElseThrow());
            case COMPENSATING -> new SagaCommand.DeprovisionLine(order.id(), order.lineId().orElseThrow());
            case PENDING_ELIGIBILITY, COMPLETED, REJECTED, CANCELLED -> null;
        });
    }
}
