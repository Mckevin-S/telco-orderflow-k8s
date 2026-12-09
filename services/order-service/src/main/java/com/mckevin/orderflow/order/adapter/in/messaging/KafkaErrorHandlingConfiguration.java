package com.mckevin.orderflow.order.adapter.in.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.mckevin.orderflow.order.application.OrderNotFoundException;
import com.mckevin.orderflow.order.domain.IllegalOrderTransitionException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Erreurs techniques : 3 nouvelles tentatives. Erreurs métier ou messages illisibles :
 * envoi direct vers le topic « .DLT » pour analyse, sans bloquer la partition.
 */
@Configuration
@ConditionalOnProperty(name = "orderflow.mode", havingValue = "platform")
public class KafkaErrorHandlingConfiguration {

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(template), new FixedBackOff(1_000L, 3));
        handler.addNotRetryableExceptions(IllegalOrderTransitionException.class, OrderNotFoundException.class,
                JsonProcessingException.class, IllegalArgumentException.class);
        return handler;
    }
}
