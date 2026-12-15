package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.domain.journal.JournalEntry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record EntryResponse(
        UUID id,
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        Map<String, String> metadata,
        List<LineResponse> lines) {

    public static EntryResponse from(JournalEntry entry) {
        return new EntryResponse(
                entry.id(),
                entry.sourceSystem(),
                entry.externalId(),
                entry.description(),
                entry.occurredAt(),
                entry.postedAt(),
                entry.reversesEntryId(),
                entry.metadata(),
                entry.lines().stream().map(LineResponse::from).toList());
    }
}
