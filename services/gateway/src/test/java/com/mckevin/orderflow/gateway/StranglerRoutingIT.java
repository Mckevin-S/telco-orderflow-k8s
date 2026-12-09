package com.mckevin.orderflow.gateway;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StranglerRoutingIT {

    static final MockWebServer legacy = start();
    static final MockWebServer orderService = start();

    @Autowired
    WebTestClient client;

    static MockWebServer start() {
        try {
            MockWebServer server = new MockWebServer();
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void uris(DynamicPropertyRegistry registry) {
        registry.add("LEGACY_OMS_URI", () -> legacy.url("/").toString());
        registry.add("ORDER_SERVICE_URI", () -> orderService.url("/").toString());
    }

    @AfterAll
    static void stop() throws IOException {
        legacy.shutdown();
        orderService.shutdown();
    }

    @Test
    void route_la_prise_de_commande_vers_le_nouveau_service() throws InterruptedException {
        orderService.enqueue(new MockResponse().setBody("{\"status\":\"PENDING_ELIGIBILITY\"}"));

        client.post().uri("/api/orders").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Migration-Target", "NEW");

        RecordedRequest received = orderService.takeRequest();
        assertThat(received.getPath()).isEqualTo("/api/orders");
    }

    @Test
    void reecrit_le_chemin_vers_le_legacy_pour_l_eligibilite() throws InterruptedException {
        legacy.enqueue(new MockResponse().setBody("<eligibility/>"));

        client.get().uri("/api/eligibility?postalCode=87000&offer=FIBRE-2G").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Migration-Target", "LEGACY");

        assertThat(legacy.takeRequest().getPath()).isEqualTo("/oms/eligibility?postalCode=87000&offer=FIBRE-2G");
    }

    @Test
    void publie_l_avancement_de_la_migration() {
        client.get().uri("/migration/routes").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.total").isEqualTo(3)
                .jsonPath("$.migrated").isEqualTo(1)
                .jsonPath("$.progressPercent").isEqualTo(33);
    }
}
