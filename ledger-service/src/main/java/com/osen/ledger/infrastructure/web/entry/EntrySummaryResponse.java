package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.domain.journal.EntrySummary;
import java.time.Instant;
import java.util.UUID;

public record EntrySummaryResponse(
        UUID id,
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        String currency,
        String amount) {

    public static EntrySummaryResponse from(EntrySummary entry) {
        return new EntrySummaryResponse(
                entry.id(),
                entry.sourceSystem(),
                entry.externalId(),
                entry.description(),
                entry.occurredAt(),
                entry.postedAt(),
                entry.reversesEntryId(),
                entry.currency(),
                entry.amount().toPlainString());
    }
}
