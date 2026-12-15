package com.osen.ledger.domain.journal;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record NewEntry(
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        List<Line> lines,
        UUID reversesEntryId,
        Map<String, String> metadata) {

    public NewEntry(
            String sourceSystem,
            String externalId,
            String description,
            Instant occurredAt,
            List<Line> lines,
            Map<String, String> metadata) {
        this(sourceSystem, externalId, description, occurredAt, lines, null, metadata);
    }

    public NewEntry withOccurredAt(Instant newOccurredAt) {
        return new NewEntry(sourceSystem, externalId, description, newOccurredAt, lines, reversesEntryId, metadata);
    }
}
