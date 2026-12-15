package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.journal.JournalEntry;
import com.osen.ledger.domain.journal.Line;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mensaje de {@code ledger.entries.v1}. Lleva los datos de cada cuenta para que quien lo consume no tenga que
 * preguntarle al ledger. El ejemplo del contrato está en {@code contracts/entry-posted.json}.
 */
public record EntryPostedMessage(
        String eventType,
        int schemaVersion,
        UUID entryId,
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        Map<String, String> metadata,
        List<MessageLine> lines) {

    /** El monto va como texto para no perder decimales. */
    public record MessageLine(
            String accountCode, String accountName, String accountType, String side, String amount, String currency) {}

    public static EntryPostedMessage from(JournalEntry entry, Map<UUID, Account> accounts) {
        return new EntryPostedMessage(
                "EntryPosted",
                1,
                entry.id(),
                entry.sourceSystem(),
                entry.externalId(),
                entry.description(),
                entry.occurredAt(),
                entry.postedAt(),
                entry.reversesEntryId(),
                entry.metadata(),
                entry.lines().stream()
                        .map(posted ->
                                line(posted.line(), accounts.get(posted.line().accountId())))
                        .toList());
    }

    private static MessageLine line(Line line, Account account) {
        return new MessageLine(
                account.code(),
                account.name(),
                account.type().name(),
                line.side().name(),
                line.amount().toPlainString(),
                account.currency());
    }
}
