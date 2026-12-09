package com.mckevin.orderflow.order.platform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mckevin.orderflow.order.application.port.in.GetOrderQuery;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase.PlaceOrderCommand;
import com.mckevin.orderflow.order.domain.OrderId;
import com.mckevin.orderflow.order.domain.OrderStatus;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Saga de bout en bout avec un vrai PostgreSQL et un vrai Kafka (Testcontainers).
 * Ignoré automatiquement si Docker n'est pas disponible.
 */
@SpringBootTest(properties = "spring.datasource.password=test")
@ActiveProfiles("platform")
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Plateforme : PostgreSQL + outbox + Kafka")
class OrderPlatformIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka-native:3.8.0");

    @Autowired PlaceOrderUseCase placeOrder;
    @Autowired GetOrderQuery getOrder;
    @Autowired KafkaTemplate<String, String> template;
    @Autowired ObjectMapper json;

    @Test
    void publie_les_commandes_via_l_outbox_et_avance_sur_les_reponses_kafka() throws Exception {
        OrderId id = placeOrder.place(new PlaceOrderCommand("CUST-42", "FIBRE-2G",
                "12 rue des Lilas", "87000", "Limoges")).id();

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "it-participant",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"),
                new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("orderflow.saga.commands"));

            JsonNode check = awaitCommand(consumer, id, "CheckEligibility");
            assertThat(check.get("postalCode").asText()).isEqualTo("87000");

            reply(id, "{\"messageId\":\"r1\",\"orderId\":\"%s\",\"type\":\"ELIGIBILITY_CONFIRMED\"}");
            awaitCommand(consumer, id, "ProvisionLine");

            reply(id, "{\"messageId\":\"r2\",\"orderId\":\"%s\",\"type\":\"LINE_PROVISIONED\",\"lineId\":\"LINE-9\"}");
            JsonNode bill = awaitCommand(consumer, id, "BillCustomer");
            assertThat(bill.get("lineId").asText()).isEqualTo("LINE-9");

            reply(id, "{\"messageId\":\"r3\",\"orderId\":\"%s\",\"type\":\"CUSTOMER_BILLED\",\"invoiceId\":\"INV-9\"}");
            await().atMost(Duration.ofSeconds(20))
                    .until(() -> getOrder.get(id).status() == OrderStatus.COMPLETED);
        }
    }

    private void reply(OrderId id, String template) throws Exception {
        this.template.send("orderflow.saga.replies", id.toString(), template.formatted(id)).get();
    }

    private JsonNode awaitCommand(KafkaConsumer<String, String> consumer, OrderId id, String type) {
        List<JsonNode> found = new ArrayList<>();
        await().atMost(Duration.ofSeconds(30)).until(() -> {
            for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                JsonNode node = json.readTree(r.value());
                if (r.key().equals(id.toString()) && node.get("commandType").asText().equals(type)) {
                    found.add(node);
                }
            }
            return !found.isEmpty();
        });
        return found.getFirst();
    }
}
