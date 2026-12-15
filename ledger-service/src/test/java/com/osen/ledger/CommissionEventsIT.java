package com.osen.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osen.ledger.application.port.JournalRepository;
import com.osen.ledger.application.service.AccountService;
import com.osen.ledger.application.service.DeadLetterService;
import com.osen.ledger.application.service.PostingRuleService;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.AccountType;
import com.osen.ledger.domain.account.NewAccount;
import com.osen.ledger.domain.deadletter.DeadLetter;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import com.osen.ledger.domain.exception.ConflictException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.journal.JournalEntry;
import com.osen.ledger.domain.posting.PostingRule;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import reactor.core.publisher.Flux;

@SpringBootTest(properties = "ledger.messaging.enabled=true")
@Import({Containers.class, KafkaContainers.class})
class CommissionEventsIT {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<Object, Object> kafka;

    @Autowired
    AccountService accounts;

    @Autowired
    JournalRepository journal;

    @Autowired
    DeadLetterService deadLetters;

    @Autowired
    PostingRuleService rules;

    @Test
    void aRepeatedEventIsBookedOnce() throws Exception {
        UUID participant = UUID.randomUUID();
        UUID aggregate = UUID.randomUUID();
        String code = "payable:participant:" + participant + ":PEN";
        String message = accrual(UUID.randomUUID(), aggregate, participant, "50.00");
        String marker = accrual(UUID.randomUUID(), UUID.randomUUID(), participant, "1.00");
        // El mismo hecho reenviado con otro id de mensaje (reintento del outbox) no se contabiliza dos veces.
        String redelivery = accrual(UUID.randomUUID(), aggregate, participant, "50.00");

        for (String sent : List.of(message, message, redelivery, marker)) {
            kafka.send("commissions.events.v1", participant.toString(), sent).get();
        }

        assertEquals(new BigDecimal("51.00"), awaitBalance(code, new BigDecimal("51.00")));

        // El asiento queda identificado con el id de la comisión del motor, para poder conciliarlo.
        JournalEntry entry =
                journal.findBySource("commissions-engine", aggregate.toString()).block();
        assertEquals("ACCRUED", entry.metadata().get("factType"));
    }

    @Test
    void aGenericBusinessEventIsBookedThroughItsPostingRule() throws Exception {
        String tag = tag();
        String bankCode = "bank:" + tag;
        String incomeCode = "income:" + tag;
        createBankAndIncome(bankCode, incomeCode);
        rules.save(new PostingRule("kafka-core-" + tag, "Deposit", bankCode, "income:{ref}"))
                .block();
        String event =
                """
                {"sourceSystem":"kafka-core-%s","eventId":"e1","eventType":"Deposit",
                 "occurredAt":"2026-12-10T12:00:00Z","amount":"75.00","currency":"PEN",
                 "attributes":{"ref":"%s"}}
                """
                        .formatted(tag, tag);

        kafka.send("ledger.events.v1", tag, event).get();
        kafka.send("ledger.events.v1", tag, event).get();

        assertEquals(new BigDecimal("75.00"), awaitBalance(bankCode, new BigDecimal("75.00")));
    }

    @Test
    void aMessageThatCannotBeBookedIsStoredAndReprocessedOnceAfterFixingTheCause() throws Exception {
        String tag = tag();
        String source = "dlt-core-" + tag;
        String event =
                """
                {"sourceSystem":"%s","eventId":"d1","eventType":"Deposit",
                 "occurredAt":"2026-12-10T12:00:00Z","amount":"30.00","currency":"PEN"}
                """
                        .formatted(source);

        // Sin regla de contabilización el mensaje no se puede contabilizar: va al .dlt sin reintentos.
        kafka.send("ledger.events.v1", tag, event).get();
        DeadLetter letter = awaitLetter(source);
        assertEquals(DeadLetterStatus.PENDING, letter.status());
        assertEquals("ledger.events.v1", letter.originalTopic());

        // Reprocesarlo sin arreglar la causa lo deja pendiente con el motivo.
        DeadLetter failed = deadLetters.reprocess(letter.id()).block();
        assertEquals(DeadLetterStatus.PENDING, failed.status());
        assertEquals(1, failed.attempts());
        assertTrue(failed.lastError().contains("no posting rule"));

        // Arreglada la causa, se reprocesa y queda contabilizado una sola vez.
        String bank = "bank:" + tag;
        String income = "income:" + tag;
        createBankAndIncome(bank, income);
        rules.save(new PostingRule(source, "Deposit", bank, income)).block();

        assertEquals(
                DeadLetterStatus.REPROCESSED,
                deadLetters.reprocess(letter.id()).block().status());
        JournalEntry booked = journal.findBySource(source, "d1").block();
        assertEquals("30.00", booked.lines().getFirst().line().amount().toPlainString());
        assertThrows(
                ConflictException.class,
                () -> deadLetters.reprocess(letter.id()).block());
    }

    @Test
    void aDeadLetterCanOnlyBeDiscardedWithANote() throws Exception {
        String tag = tag();
        String source = "dlt-discard-" + tag;
        String event =
                """
                {"sourceSystem":"%s","eventId":"x","eventType":"Nope","occurredAt":"2026-12-10T12:00:00Z",
                 "amount":"1.00","currency":"PEN"}
                """
                        .formatted(source);
        kafka.send("ledger.events.v1", tag, event).get();
        DeadLetter letter = awaitLetter(source);

        assertThrows(
                InvalidEntryException.class,
                () -> deadLetters.discard(letter.id(), " ").block());
        DeadLetter discarded =
                deadLetters.discard(letter.id(), "evento de prueba").block();
        assertEquals(DeadLetterStatus.DISCARDED, discarded.status());
        assertEquals("evento de prueba", discarded.note());
    }

    private static String tag() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String accrual(UUID eventId, UUID aggregateId, UUID participant, String amount) {
        return """
                {"eventId":"%s","eventType":"CommissionAccrued","schemaVersion":1,
                 "aggregateType":"Commission","aggregateId":"%s",
                 "payload":{"occurredAt":"2026-12-02T12:00:00Z","participantId":"%s",
                            "amount":{"amount":"%s","currency":"PEN"}}}
                """
                .formatted(eventId, aggregateId, participant, amount);
    }

    private void createBankAndIncome(String bank, String income) {
        accounts.create(new NewAccount(bank, "Banco", AccountType.ASSET, "PEN", true))
                .block();
        accounts.create(new NewAccount(income, "Ingreso", AccountType.REVENUE, "PEN", false))
                .block();
    }

    private DeadLetter awaitLetter(String source) {
        return Flux.interval(Duration.ofMillis(200))
                .concatMap(tick -> deadLetters
                        .list(null, 200)
                        .filter(letter -> letter.payload().contains("\"" + source + "\""))
                        .next())
                .blockFirst(TIMEOUT);
    }

    private BigDecimal awaitBalance(String code, BigDecimal expected) {
        return Flux.interval(Duration.ofMillis(200))
                .concatMap(tick -> accounts.list()
                        .filter(account -> account.code().equals(code))
                        .next())
                .map(Account::balance)
                .filter(expected::equals)
                .blockFirst(TIMEOUT);
    }
}
