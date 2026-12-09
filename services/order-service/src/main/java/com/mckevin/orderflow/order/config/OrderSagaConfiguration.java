package com.mckevin.orderflow.order.config;

import com.mckevin.orderflow.order.application.OrderSagaService;
import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

/** Câble le cœur hexagonal (sans annotation Spring) avec les adaptateurs du mode choisi. */
@Configuration
public class OrderSagaConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    OrderSagaService orderSagaService(OrderRepository orders, SagaCommandPublisher publisher, Clock clock) {
        return new OrderSagaService(orders, publisher, clock);
    }

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "orderflow.mode", havingValue = "platform")
    static class PlatformConfiguration {

        @Bean
        @Primary
        TransactionalOrderUseCases transactionalOrderUseCases(OrderSagaService service,
                                                             PlatformTransactionManager transactionManager) {
            return new TransactionalOrderUseCases(service, new TransactionTemplate(transactionManager));
        }
    }
}
