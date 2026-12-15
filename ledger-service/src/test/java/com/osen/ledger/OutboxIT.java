package com.osen.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.osen.ledger.application.model.ReversalCommand;
import com.osen.ledger.application.service.AccountService;
import com.osen.ledger.application.service.PostingService;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.AccountType;
import com.osen.ledger.domain.account.NewAccount;
import com.osen.ledger.domain.exception.InsufficientFundsException;
import com.osen.ledger.domain.journal.JournalEntry;
import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.NewEntry;
import com.osen.ledger.domain.journal.Side;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "ledger.messaging.enabled=true")
@Import({Containers.class, KafkaContainers.class})
class OutboxIT {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");

    @Autowired
    AccountService accounts;

    @Autowired
    PostingService postings;

    @Autowired
    DatabaseClient db;

    @Autowired
    JsonMapper json;

    @Autowired
    KafkaContainer kafka;

    @Test
    void anEntryAndItsReversalArePublishedOnceEachInOrder() throws IOException {
        Account bank = account(AccountType.ASSET);
        Account income = account(AccountType.REVENUE);
        NewEntry sale = entry(bank, income, "50.00");

        JournalEntry posted = postings.post(sale).block().entry();
        postings.post(sale).block(); // repetido: no genera otro evento
        JournalEntry reversal = postings.reverse(posted.id(), new ReversalCommand(null, null, "Undo", NOW))
                .block()
                .entry();

        List<ConsumerRecord<String, String>> published = consume(posted.id(), 2);

        assertEquals(2, published.size());
        assertEquals(posted.id().toString(), published.get(1).key());
        JsonNode first = json.readTree(published.get(0).value());
        JsonNode second = json.readTree(published.get(1).value());
        assertEquals(posted.id().toString(), first.get("entryId").asString());
        assertEquals(reversal.id().toString(), second.get("entryId").asString());
        assertEquals(posted.id().toString(), second.get("reversesEntryId").asString());
        assertEquals(bank.code(), first.get("lines").get(0).get("accountCode").asString());
        assertEquals("50.00", first.get("lines").get(0).get("amount").asString());

        JsonNode contract = json.readTree(Files.readString(Path.of("../contracts/entry-posted.json")));
        assertEquals(contract.propertyNames(), first.propertyNames());
        assertEquals(
                contract.get("lines").get(0).propertyNames(),
                first.get("lines").get(0).propertyNames());
    }

    @Test
    void aRejectedEntryLeavesNothingInTheOutbox() {
        Account bank = account(AccountType.ASSET);
        Account income = account(AccountType.REVENUE);
        long before = outboxRows();

        // Sacar dinero de un banco sin saldo ni sobregiro.
        assertThrows(InsufficientFundsException.class, () -> postings.post(entry(income, bank, "10.00"))
                .block());

        assertEquals(before, outboxRows());
    }

    private long outboxRows() {
        return db.sql("SELECT count(*) AS total FROM outbox")
                .map(row -> row.get("total", Long.class))
                .one()
                .block();
    }

    private Account account(AccountType type) {
        String code = "outbox:" + UUID.randomUUID();
        return accounts.create(new NewAccount(code, "Outbox", type, "PEN", false))
                .block();
    }

    private static NewEntry entry(Account debit, Account credit, String amount) {
        return new NewEntry(
                "outbox-it",
                UUID.randomUUID().toString(),
                "Sale",
                NOW,
                List.of(
                        new Line(debit.id(), Side.DEBIT, new BigDecimal(amount)),
                        new Line(credit.id(), Side.CREDIT, new BigDecimal(amount))),
                null,
                Map.of());
    }

    // Lee el tema desde el principio y se queda con los mensajes de un asiento (la clave).
    private List<ConsumerRecord<String, String>> consume(UUID key, int expected) {
        Map<String, Object> config = Map.of(
                "bootstrap.servers",
                kafka.getBootstrapServers(),
                "group.id",
                "outbox-it-" + UUID.randomUUID(),
                "auto.offset.reset",
                "earliest");
        var factory = new DefaultKafkaConsumerFactory<>(config, new StringDeserializer(), new StringDeserializer());
        var found = new ArrayList<ConsumerRecord<String, String>>();
        try (var consumer = factory.createConsumer()) {
            consumer.subscribe(List.of("ledger.entries.v1"));
            Instant deadline = Instant.now().plusSeconds(30);
            while (found.size() < expected && Instant.now().isBefore(deadline)) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (record.key().equals(key.toString())) {
                        found.add(record);
                    }
                }
            }
        }
        return found;
    }
}
