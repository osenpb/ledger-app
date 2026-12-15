package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.domain.period.TrialBalanceRow;
import com.osen.ledger.infrastructure.persistence.entity.AccountEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface TrialBalanceR2dbcRepository extends ReactiveCrudRepository<AccountEntity, UUID> {

    @Query(
            """
            SELECT a.id AS account_id, a.code, a.name, a.type, a.currency,
                   COALESCE(SUM(l.amount) FILTER (WHERE l.side = 'DEBIT'), 0) AS debit,
                   COALESCE(SUM(l.amount) FILTER (WHERE l.side = 'CREDIT'), 0) AS credit
            FROM account a
            LEFT JOIN (journal_line l JOIN journal_entry e ON e.id = l.entry_id
                       AND (CAST(:asOf AS TIMESTAMPTZ) IS NULL OR e.occurred_at <= :asOf)) ON l.account_id = a.id
            GROUP BY a.id, a.code, a.name, a.type, a.currency
            ORDER BY a.currency, a.code
            """)
    Flux<TrialBalanceRow> trialBalance(Instant asOf);
}
