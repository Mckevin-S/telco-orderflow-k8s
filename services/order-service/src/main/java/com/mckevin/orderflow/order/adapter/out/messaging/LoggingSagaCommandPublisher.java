package com.mckevin.orderflow.order.adapter.out.messaging;

import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Adaptateur provisoire du lot 1 : journalise les commandes de saga et les garde en mémoire
 * (consultables via l'API). Remplacé par un producteur Kafka au lot 2.
 */
@Component
public class LoggingSagaCommandPublisher implements SagaCommandPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingSagaCommandPublisher.class);

    private final List<SagaCommand> sent = new CopyOnWriteArrayList<>();

    @Override
    public void publish(SagaCommand command) {
        LOG.info("Commande de saga émise : {}", command);
        sent.add(command);
    }

    public List<SagaCommand> sentFor(com.mckevin.orderflow.order.domain.OrderId orderId) {
        return sent.stream().filter(c -> c.orderId().equals(orderId)).toList();
    }
}
