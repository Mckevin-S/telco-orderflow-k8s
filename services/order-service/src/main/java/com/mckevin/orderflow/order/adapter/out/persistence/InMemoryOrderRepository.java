package com.mckevin.orderflow.order.adapter.out.persistence;

import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Persistance en mémoire du lot 1 ; remplacée par PostgreSQL + outbox transactionnelle au lot 2. */
@Repository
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
