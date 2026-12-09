package com.mckevin.orderflow.order.adapter.out.persistence.jpa;

import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.domain.CustomerId;
import com.mckevin.orderflow.order.domain.InstallationAddress;
import com.mckevin.orderflow.order.domain.InvoiceId;
import com.mckevin.orderflow.order.domain.LineId;
import com.mckevin.orderflow.order.domain.OfferCode;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;
import com.mckevin.orderflow.order.domain.OrderStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

/** Adaptateur PostgreSQL du port OrderRepository (mode « platform »). */
@Repository
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "platform")
public class JpaOrderRepository implements OrderRepository {

    private final OrderSpringDataRepository jpa;

    public JpaOrderRepository(OrderSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Order order) {
        OrderJpaEntity entity = jpa.findById(order.id().value()).orElseGet(OrderJpaEntity::empty);
        entity.setId(order.id().value());
        entity.setCustomerId(order.customerId().value());
        entity.setOfferCode(order.offerCode().value());
        entity.setStreet(order.address().street());
        entity.setPostalCode(order.address().postalCode());
        entity.setCity(order.address().city());
        entity.setStatus(order.status().name());
        entity.setHistory(order.history().stream().map(OrderStatus::name).collect(Collectors.joining(",")));
        entity.setLineId(order.lineId().map(LineId::value).orElse(null));
        entity.setInvoiceId(order.invoiceId().map(InvoiceId::value).orElse(null));
        entity.setFailureReason(order.failureReason().orElse(null));
        entity.setPlacedAt(order.placedAt());
        jpa.save(entity);
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return jpa.findById(id.value()).map(JpaOrderRepository::toDomain);
    }

    static Order toDomain(OrderJpaEntity e) {
        return Order.restore(
                new OrderId(e.getId()),
                new CustomerId(e.getCustomerId()),
                OfferCode.of(e.getOfferCode()),
                new InstallationAddress(e.getStreet(), e.getPostalCode(), e.getCity()),
                e.getPlacedAt(),
                Arrays.stream(e.getHistory().split(",")).map(OrderStatus::valueOf).toList(),
                e.getLineId() == null ? null : new LineId(e.getLineId()),
                e.getInvoiceId() == null ? null : new InvoiceId(e.getInvoiceId()),
                e.getFailureReason());
    }
}
