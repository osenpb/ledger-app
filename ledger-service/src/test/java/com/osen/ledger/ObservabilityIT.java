package com.osen.ledger;

import com.osen.ledger.application.service.DeadLetterService;
import com.osen.ledger.domain.deadletter.NewDeadLetter;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@Import(Containers.class)
class ObservabilityIT {

    @Autowired
    ApplicationContext context;

    @Autowired
    DeadLetterService letters;

    @Test
    void healthReportsTheDatabaseAndThePendingDeadLettersAndTheMetricIsExposed() {
        WebTestClient client = WebTestClient.bindToApplicationContext(context).build();

        client.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo("UP")
                .jsonPath("$.components.deadLetters.status")
                .isEqualTo("UP")
                .jsonPath("$.components.r2dbc.status")
                .isEqualTo("UP");

        long before = letters.pendingCount().block();
        letters.record(new NewDeadLetter(
                        "t", null, "{}", "boom", "t.dlt", 0, UUID.randomUUID().getLeastSignificantBits()))
                .block();

        client.get()
                .uri("/actuator/health")
                .exchange()
                .expectBody()
                .jsonPath("$.components.deadLetters.details.pending")
                .isEqualTo((int) (before + 1));
        client.get()
                .uri("/actuator/metrics/ledger.dead_letters.pending")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.name")
                .isEqualTo("ledger.dead_letters.pending");
    }
}
