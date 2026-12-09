package com.mckevin.orderflow.order.adapter.out.messaging.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.TimeUnit;

/**
 * Relais de l'outbox : publie les messages en attente dans Kafka (clé = id de commande,
 * donc ordre garanti par commande), puis les marque publiés. Livraison « au moins une fois » :
 * les participants dédupliquent sur messageId.
 */
@Component
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "platform")
public class OutboxRelay {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final Clock clock;
    private final String topic;
    private final int batchSize;

    public OutboxRelay(OutboxRepository outbox, KafkaTemplate<String, String> kafka, Clock clock,
                       @Value("${orderflow.kafka.commands-topic}") String topic,
                       @Value("${orderflow.outbox.batch-size:50}") int batchSize) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.clock = clock;
        this.topic = topic;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${orderflow.outbox.poll-interval-ms:500}")
    @Transactional
    public void relay() {
        for (OutboxMessageEntity message : outbox.lockNextBatch(batchSize)) {
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    topic, message.getAggregateId().toString(), message.getPayload());
            record.headers().add("commandType", message.getMessageType().getBytes(StandardCharsets.UTF_8));
            try {
                kafka.send(record).get(5, TimeUnit.SECONDS);
                message.markPublished(clock.instant());
            } catch (Exception e) {
                message.markFailedAttempt();
                LOG.warn("Publication différée du message {} ({} tentatives) : {}",
                        message.getId(), message.getAttempts(), e.getMessage());
                break;
            }
        }
    }
}
