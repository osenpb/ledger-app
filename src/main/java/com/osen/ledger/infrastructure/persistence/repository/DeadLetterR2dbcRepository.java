package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.infrastructure.persistence.entity.DeadLetterEntity;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DeadLetterR2dbcRepository extends ReactiveCrudRepository<DeadLetterEntity, UUID> {

    @Query(
            """
            INSERT INTO dead_letter (original_topic, message_key, payload, error, dlt_topic, dlt_partition, dlt_offset)
            VALUES (:originalTopic, :messageKey, :payload, :error, :dltTopic, :dltPartition, :dltOffset)
            ON CONFLICT (dlt_topic, dlt_partition, dlt_offset) DO NOTHING
            RETURNING *
            """)
    Mono<DeadLetterEntity> insertIfAbsent(
            String originalTopic,
            String messageKey,
            String payload,
            String error,
            String dltTopic,
            int dltPartition,
            long dltOffset);

    @Query("SELECT * FROM dead_letter WHERE (CAST(:status AS VARCHAR) IS NULL OR status = :status) "
            + "ORDER BY received_at DESC LIMIT :limit")
    Flux<DeadLetterEntity> list(String status, int limit);

    @Query("SELECT COUNT(*) FROM dead_letter WHERE status = :status")
    Mono<Long> countByStatus(String status);
}
