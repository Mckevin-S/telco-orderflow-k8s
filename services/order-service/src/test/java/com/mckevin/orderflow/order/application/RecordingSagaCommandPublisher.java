package com.mckevin.orderflow.order.application;

import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;

import java.util.ArrayList;
import java.util.List;

/** Double de test qui mémorise les commandes émises par la saga. */
public class RecordingSagaCommandPublisher implements SagaCommandPublisher {

    private final List<SagaCommand> published = new ArrayList<>();

    @Override
    public void publish(SagaCommand command) {
        published.add(command);
    }

    public List<SagaCommand> published() {
        return List.copyOf(published);
    }

    public SagaCommand last() {
        return published.getLast();
    }
}
