package com.mckevin.orderflow.order.adapter.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface OrderSpringDataRepository extends JpaRepository<OrderJpaEntity, UUID> {
}
