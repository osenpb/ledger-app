package com.osen.reconciliation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.domain.ledger.Account;
import com.osen.reconciliation.domain.ledger.AccountMovement;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import reactor.core.publisher.Mono;

/** Consume los ejemplos de {@code contracts/}: si el contrato cambia y este servicio no, falla aquí. */
@SpringBootTest
@Import({Containers.class, KafkaContainers.class})
class ProjectionIT {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<Object, Object> kafka;

    @Autowired
    LedgerProjection ledger;

    @Test
    void thePublishedExamplesAreProjectedAndARepeatedEntryCountsOnce() throws Exception {
        String account = contract("account-created.json").replace("bank:main", "bank:contract");
        String entry = contract("entry-posted.json").replace("bank:main", "bank:contract");

        kafka.send("ledger.accounts.v1", "a", account).get();
        kafka.send("ledger.entries.v1", "k", entry).get();
        kafka.send("ledger.entries.v1", "k", entry).get();
        // Misma clave, misma partición: cuando llega este, los anteriores ya se procesaron.
        String marker = entry.replace("7f1c0f6e-2b7a-4a53-9a53-0c3f3a1d9b10", "00000000-0000-0000-0000-000000000001");
        kafka.send("ledger.entries.v1", "k", marker).get();

        UUID markerId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        Account bank = await(ledger.findAccount("bank:contract"));
        List<AccountMovement> movements = await(Mono.defer(() -> ledger.movements(
                        bank.code(), Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-31T00:00:00Z"))
                .collectList()
                .filter(found ->
                        found.stream().anyMatch(movement -> movement.entryId().equals(markerId)))));

        assertEquals(2, movements.size());
        assertEquals(new BigDecimal("50.00"), movements.getFirst().amount());
    }

    // Repite la consulta hasta que devuelva algo.
    private static <T> T await(Mono<T> attempt) {
        return attempt.repeatWhenEmpty(Integer.MAX_VALUE, empty -> empty.delayElements(Duration.ofMillis(200)))
                .block(TIMEOUT);
    }

    private static String contract(String name) throws IOException {
        return Files.readString(Path.of("../contracts", name));
    }
}
