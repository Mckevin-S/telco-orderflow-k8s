package com.mckevin.orderflow.order.config;

import com.mckevin.orderflow.order.application.OrderSagaService;
import com.mckevin.orderflow.order.application.port.out.OrderRepository;
import com.mckevin.orderflow.order.application.port.out.SagaCommandPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Câble le cœur hexagonal (sans annotation Spring) avec les adaptateurs. */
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
}
