package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.domain.journal.JournalEntry;
import java.time.Instant;
import java.util.UUID;

/** Aviso por SSE: lo justo para mostrar una notificación; el detalle se pide por la API. */
public record EntryNotice(
        UUID id, String sourceSystem, String externalId, String description, Instant postedAt, UUID reversesEntryId) {

    public static EntryNotice from(JournalEntry entry) {
        return new EntryNotice(
                entry.id(),
                entry.sourceSystem(),
                entry.externalId(),
                entry.description(),
                entry.postedAt(),
                entry.reversesEntryId());
    }
}
