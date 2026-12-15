package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.domain.EntrySummary;
import com.osen.ledger.domain.LedgerTotal;
import com.osen.ledger.infrastructure.persistence.entity.JournalEntryEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface JournalEntryR2dbcRepository extends ReactiveCrudRepository<JournalEntryEntity, UUID> {

    @Query(
            """
            INSERT INTO journal_entry (source_system, external_id, description, occurred_at, reverses_entry_id, metadata)
            VALUES (:sourceSystem, :externalId, :description, :occurredAt, :reversesEntryId, :metadata)
            ON CONFLICT (source_system, external_id) DO NOTHING
            RETURNING id
            """)
    Mono<UUID> insertIfAbsent(
            String sourceSystem,
            String externalId,
            String description,
            Instant occurredAt,
            UUID reversesEntryId,
            String metadata);

    Mono<JournalEntryEntity> findBySourceSystemAndExternalId(String sourceSystem, String externalId);

    Mono<Boolean> existsByReversesEntryId(UUID reversesEntryId);

    @Query("SELECT id FROM journal_entry WHERE id = :id FOR UPDATE")
    Mono<UUID> lock(UUID id);

    @Query(
            """
            SELECT COALESCE(o.metadata::jsonb ->> 'adjusts', o.external_id, e.metadata::jsonb ->> 'adjusts', e.external_id) AS external_id,
                   a.currency,
                   SUM(CASE WHEN e.reverses_entry_id IS NULL THEN l.amount ELSE -l.amount END) AS amount
            FROM journal_entry e
            LEFT JOIN journal_entry o ON o.id = e.reverses_entry_id
            JOIN journal_line l ON l.entry_id = e.id AND l.side = 'DEBIT'
            JOIN account a ON a.id = l.account_id
            WHERE e.source_system = :sourceSystem
              AND e.occurred_at >= :from AND e.occurred_at < :to
              AND (CAST(:eventType AS VARCHAR) IS NULL
                   OR COALESCE(o.metadata, e.metadata)::jsonb ->> 'factType' = :eventType
                   OR COALESCE(o.metadata, e.metadata)::jsonb ->> 'eventType' = :eventType)
            GROUP BY 1, a.currency
            HAVING SUM(CASE WHEN e.reverses_entry_id IS NULL THEN l.amount ELSE -l.amount END) <> 0
            ORDER BY 1
            """)
    Flux<LedgerTotal> totals(String sourceSystem, Instant from, Instant to, String eventType);

    @Query(
            """
            WITH recent AS (
                SELECT * FROM journal_entry WHERE posted_at < :before ORDER BY posted_at DESC, id DESC LIMIT :limit
            )
            SELECT r.id, r.source_system, r.external_id, r.description, r.occurred_at, r.posted_at,
                   r.reverses_entry_id, a.currency, SUM(l.amount) AS amount
            FROM recent r
            JOIN journal_line l ON l.entry_id = r.id AND l.side = 'DEBIT'
            JOIN account a ON a.id = l.account_id
            GROUP BY r.id, r.source_system, r.external_id, r.description, r.occurred_at, r.posted_at,
                     r.reverses_entry_id, a.currency
            ORDER BY r.posted_at DESC, r.id DESC
            """)
    Flux<EntrySummary> recent(Instant before, int limit);
}
