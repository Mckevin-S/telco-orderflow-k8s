package com.mckevin.orderflow.order.application;

import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Double de test du port de persistance. */
public class InMemoryOrderRepositoryFake implements OrderRepository {

    private final Map<OrderId, Order> store = new HashMap<>();

    @Override
    public void save(Order order) {
        store.put(order.id(), order);
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return Optional.ofNullable(store.get(id));
    }
}
