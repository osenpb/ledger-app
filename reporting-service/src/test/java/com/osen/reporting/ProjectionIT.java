package com.osen.reporting;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Consumes the examples in {@code contracts/}: if the contract changes and this service does not, it fails here. */
@SpringBootTest
@Import({Containers.class, KafkaContainers.class})
class ProjectionIT {

    @Autowired
    KafkaTemplate<Object, Object> kafka;

    @Autowired
    ApplicationContext context;

    @Test
    void thePublishedExamplesAreProjectedAndARepeatedEntryCountsOnce() throws Exception {
        String account = contract("account-created.json");
        String entry = contract("entry-posted.json");
        kafka.send("ledger.accounts.v1", "a", account).get();
        kafka.send("ledger.entries.v1", "k", entry).get();
        kafka.send("ledger.entries.v1", "k", entry).get();
        String marker = entry.replace("7f1c0f6e-2b7a-4a53-9a53-0c3f3a1d9b10", "00000000-0000-0000-0000-000000000001");
        kafka.send("ledger.entries.v1", "k", marker).get();

        WebTestClient client = WebTestClient.bindToApplicationContext(context).build();
        // The marker is on the same key and partition: once it counts, the repeated entry has been handled.
        Awaitility.await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> client.get()
                .uri("/api/reports/balance-sheet?asOf=2026-12-31T00:00:00Z")
                .exchange()
                .expectBody()
                .jsonPath("$.currencies[?(@.currency=='PEN')].totalAssets")
                .isEqualTo("100.00")
                .jsonPath("$.currencies[?(@.currency=='PEN')].balanced")
                .isEqualTo(true));
    }

    private static String contract(String name) throws IOException {
        return Files.readString(Path.of("../contracts", name));
    }
}
