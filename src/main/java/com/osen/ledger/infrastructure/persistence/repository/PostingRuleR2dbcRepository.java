package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.infrastructure.persistence.entity.PostingRuleEntity;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PostingRuleR2dbcRepository extends ReactiveCrudRepository<PostingRuleEntity, UUID> {

    @Query(
            """
            INSERT INTO posting_rule (source_system, event_type, debit_account, credit_account)
            VALUES (:sourceSystem, :eventType, :debitAccount, :creditAccount)
            ON CONFLICT (source_system, event_type)
            DO UPDATE SET debit_account = EXCLUDED.debit_account,
                          credit_account = EXCLUDED.credit_account,
                          updated_at = now()
            RETURNING *
            """)
    Mono<PostingRuleEntity> upsert(String sourceSystem, String eventType, String debitAccount, String creditAccount);

    Mono<PostingRuleEntity> findBySourceSystemAndEventType(String sourceSystem, String eventType);

    @Query("SELECT * FROM posting_rule ORDER BY source_system, event_type")
    Flux<PostingRuleEntity> listAll();

    @Modifying
    @Query("DELETE FROM posting_rule WHERE source_system = :sourceSystem AND event_type = :eventType")
    Mono<Integer> deleteRule(String sourceSystem, String eventType);
}
