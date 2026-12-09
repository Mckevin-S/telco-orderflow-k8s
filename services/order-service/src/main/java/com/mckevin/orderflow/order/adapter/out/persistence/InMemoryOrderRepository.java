package com.mckevin.orderflow.order.adapter.out.persistence;

import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Persistance en mémoire (mode « memory » : développement rapide et tests sans Docker). */
@Repository
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryOrderRepository implements OrderRepository {

    private final Map<OrderId, Order> store = new ConcurrentHashMap<>();

    @Override
    public void save(Order order) {
        store.put(order.id(), order);
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return Optional.ofNullable(store.get(id));
    }
}
