package com.mckevin.orderflow.order.adapter.in.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mckevin.orderflow.order.application.port.in.HandleSagaReplyUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consomme les réponses des participants et fait avancer la saga. */
@Component
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "platform")
public class SagaReplyKafkaListener {

    private static final Logger LOG = LoggerFactory.getLogger(SagaReplyKafkaListener.class);

    private final HandleSagaReplyUseCase handleReply;
    private final ObjectMapper json;

    public SagaReplyKafkaListener(HandleSagaReplyUseCase handleReply, ObjectMapper json) {
        this.handleReply = handleReply;
        this.json = json;
    }

    @KafkaListener(topics = "${orderflow.kafka.replies-topic}", groupId = "order-service")
    public void onReply(String payload) throws Exception {
        SagaReplyMessage message = json.readValue(payload, SagaReplyMessage.class);
        var outcome = handleReply.handle(message.toReply());
        LOG.info("Réponse {} pour la commande {} : {}", message.type(), message.orderId(), outcome);
    }
}
