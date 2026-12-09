package com.mckevin.orderflow.order.adapter.out.messaging;

import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;
import com.mckevin.orderflow.order.domain.OrderId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Mode « memory » : journalise les commandes de saga et les garde en mémoire. */
@Component
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "memory", matchIfMissing = true)
public class LoggingSagaCommandPublisher implements SagaCommandPublisher, SentSagaCommands {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingSagaCommandPublisher.class);

    private final List<SagaCommand> sent = new CopyOnWriteArrayList<>();

    @Override
    public void publish(SagaCommand command) {
        LOG.info("Commande de saga émise : {}", command);
        sent.add(command);
    }

    @Override
    public List<String> typesFor(OrderId orderId) {
        return sent.stream().filter(c -> c.orderId().equals(orderId))
                .map(c -> c.getClass().getSimpleName()).toList();
    }
}
