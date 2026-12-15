package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.domain.AccountMovement;
import com.osen.ledger.domain.StatementLine;
import com.osen.ledger.infrastructure.persistence.entity.JournalLineEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface JournalLineR2dbcRepository extends ReactiveCrudRepository<JournalLineEntity, Long> {

    Flux<JournalLineEntity> findByEntryIdOrderById(UUID entryId);

    @Query(
            """
            SELECT l.id, l.entry_id, e.description, e.occurred_at, l.side, l.amount, l.balance_after
            FROM journal_line l
            JOIN journal_entry e ON e.id = l.entry_id
            WHERE l.account_id = :accountId AND l.id > :after
            ORDER BY l.id
            LIMIT :limit
            """)
    Flux<StatementLine> statement(UUID accountId, long after, int limit);

    /** Movimientos de una cuenta con signo (Debe +, Haber -), tal como los lista el extracto de un banco. */
    @Query(
            """
            SELECT e.id AS entry_id, e.external_id, e.occurred_at,
                   CASE WHEN l.side = 'DEBIT' THEN l.amount ELSE -l.amount END AS amount
            FROM journal_line l
            JOIN journal_entry e ON e.id = l.entry_id
            WHERE l.account_id = :accountId AND e.occurred_at >= :from AND e.occurred_at < :to
            ORDER BY e.occurred_at, l.id
            """)
    Flux<AccountMovement> movements(UUID accountId, Instant from, Instant to);
}
