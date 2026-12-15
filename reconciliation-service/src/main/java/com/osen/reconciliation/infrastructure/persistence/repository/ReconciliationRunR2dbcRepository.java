package com.osen.reconciliation.infrastructure.persistence.repository;

import com.osen.reconciliation.domain.reconciliation.RunSummary;
import com.osen.reconciliation.infrastructure.persistence.entity.ReconciliationRunEntity;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface ReconciliationRunR2dbcRepository extends ReactiveCrudRepository<ReconciliationRunEntity, UUID> {

    @Query(
            """
            SELECT r.id, r.run_kind AS kind, r.source_system, r.period_from AS "from", r.period_to AS "to", r.created_at, r.matched,
                   COUNT(i.id) FILTER (WHERE i.status = 'OPEN') AS open,
                   COUNT(i.id) FILTER (WHERE i.status = 'RESOLVED') AS resolved,
                   COUNT(i.id) FILTER (WHERE i.status = 'IGNORED') AS ignored
            FROM reconciliation_run r
            LEFT JOIN reconciliation_item i ON i.run_id = r.id
            GROUP BY r.id
            ORDER BY r.created_at DESC
            LIMIT :limit
            """)
    Flux<RunSummary> summaries(int limit);
}
