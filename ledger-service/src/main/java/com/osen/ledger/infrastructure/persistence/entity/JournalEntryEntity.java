package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.journal.JournalEntry;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("journal_entry")
public record JournalEntryEntity(
        @Id UUID id,
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        String metadata) {

    public JournalEntry toDomain(List<JournalLineEntity> lines) {
        return new JournalEntry(
                id,
                sourceSystem,
                externalId,
                description,
                occurredAt,
                postedAt,
                reversesEntryId,
                lines.stream().map(JournalLineEntity::toDomain).toList(),
                Metadata.parse(metadata));
    }
}
