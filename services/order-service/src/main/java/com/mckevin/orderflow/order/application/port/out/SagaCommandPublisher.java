package com.mckevin.orderflow.order.application.port.out;

/** Envoie les commandes de la saga aux participants (Kafka à partir du lot 2). */
public interface SagaCommandPublisher {

    void publish(SagaCommand command);
}
