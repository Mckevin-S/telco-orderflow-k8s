package com.mckevin.orderflow.order.adapter.out.messaging.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxMessageEntity, UUID> {

    /** Verrouille un lot de messages non publiés ; SKIP LOCKED permet plusieurs réplicas du relais. */
    @Query(value = """
            SELECT * FROM outbox_messages
            WHERE published_at IS NULL
            ORDER BY created_at
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    List<OutboxMessageEntity> lockNextBatch(int batchSize);

    List<OutboxMessageEntity> findByAggregateIdOrderByCreatedAt(UUID aggregateId);
}
