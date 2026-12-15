package com.osen.reconciliation.infrastructure.messaging;

import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.domain.ledger.Account;
import com.osen.reconciliation.domain.ledger.AccountType;
import com.osen.reconciliation.domain.ledger.LedgerEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Arma la copia local del ledger. Cada mensaje declara solo los campos que este servicio usa; los ejemplos del contrato
 * están en {@code contracts/}.
 */
@Component
public class LedgerEventsListener {

    private final LedgerProjection ledger;
    private final JsonMapper json;

    public LedgerEventsListener(LedgerProjection ledger, JsonMapper json) {
        this.ledger = ledger;
        this.json = json;
    }

    record AccountCreated(String code, String name, String type, String currency) {}

    record EntryPosted(
            UUID entryId,
            String sourceSystem,
            String externalId,
            Instant occurredAt,
            Instant postedAt,
            UUID reversesEntryId,
            Map<String, String> metadata,
            List<PostedLine> lines) {}

    record PostedLine(
            String accountCode, String accountName, String accountType, String side, String amount, String currency) {}

    @KafkaListener(topics = "${reconciliation.topics.accounts}")
    void onAccount(String payload) {
        AccountCreated message = json.readValue(payload, AccountCreated.class);
        ledger.saveAccount(account(message.code(), message.name(), message.type(), message.currency()))
                .block();
    }

    @KafkaListener(topics = "${reconciliation.topics.entries}")
    void onEntry(String payload) {
        EntryPosted message = json.readValue(payload, EntryPosted.class);
        List<LedgerEntry.Line> lines = message.lines().stream()
                .map(line -> new LedgerEntry.Line(
                        account(line.accountCode(), line.accountName(), line.accountType(), line.currency()),
                        line.side(),
                        new BigDecimal(line.amount())))
                .toList();
        ledger.saveEntry(new LedgerEntry(
                        Objects.requireNonNull(message.entryId(), "entryId"),
                        message.sourceSystem(),
                        message.externalId(),
                        message.occurredAt(),
                        message.postedAt(),
                        message.reversesEntryId(),
                        Objects.requireNonNullElse(message.metadata(), Map.of()),
                        lines))
                .block();
    }

    private static Account account(String code, String name, String type, String currency) {
        return new Account(code, name, AccountType.valueOf(type), currency);
    }
}
