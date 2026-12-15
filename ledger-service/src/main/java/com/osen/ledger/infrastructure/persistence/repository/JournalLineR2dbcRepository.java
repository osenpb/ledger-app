package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.domain.period.StatementLine;
import com.osen.ledger.infrastructure.persistence.entity.JournalLineEntity;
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
}
