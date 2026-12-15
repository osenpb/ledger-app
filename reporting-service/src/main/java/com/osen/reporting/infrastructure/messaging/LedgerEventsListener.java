package com.osen.reporting.infrastructure.messaging;

import com.osen.reporting.application.port.LedgerProjection;
import com.osen.reporting.domain.account.Account;
import com.osen.reporting.domain.account.AccountType;
import com.osen.reporting.domain.entry.PostedEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Builds the local copy of the ledger. Each message declares only the fields this service uses; see contracts/. */
@Component
public class LedgerEventsListener {

    private final LedgerProjection ledger;
    private final JsonMapper json;

    public LedgerEventsListener(LedgerProjection ledger, JsonMapper json) {
        this.ledger = ledger;
        this.json = json;
    }

    record AccountCreated(String code, String name, String type, String currency) {}

    record EntryPosted(UUID entryId, Instant occurredAt, Instant postedAt, List<PostedLine> lines) {}

    record PostedLine(
            String accountCode, String accountName, String accountType, String side, String amount, String currency) {}

    @KafkaListener(topics = "${reporting.topics.accounts}")
    void onAccount(String payload) {
        AccountCreated message = json.readValue(payload, AccountCreated.class);
        ledger.saveAccount(account(message.code(), message.name(), message.type(), message.currency()))
                .block();
    }

    @KafkaListener(topics = "${reporting.topics.entries}")
    void onEntry(String payload) {
        EntryPosted message = json.readValue(payload, EntryPosted.class);
        List<PostedEntry.Line> lines = message.lines().stream()
                .map(line -> new PostedEntry.Line(
                        account(line.accountCode(), line.accountName(), line.accountType(), line.currency()),
                        line.side(),
                        new BigDecimal(line.amount())))
                .toList();
        ledger.saveEntry(new PostedEntry(
                        Objects.requireNonNull(message.entryId(), "entryId"),
                        Objects.requireNonNull(message.occurredAt(), "occurredAt"),
                        Objects.requireNonNull(message.postedAt(), "postedAt"),
                        lines))
                .block();
    }

    private static Account account(String code, String name, String type, String currency) {
        return new Account(code, name, AccountType.valueOf(type), currency);
    }
}
