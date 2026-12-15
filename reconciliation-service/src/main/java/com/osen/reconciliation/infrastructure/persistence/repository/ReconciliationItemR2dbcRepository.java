package com.osen.reconciliation.infrastructure.persistence.repository;

import com.osen.reconciliation.infrastructure.persistence.entity.ReconciliationItemEntity;
import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface ReconciliationItemR2dbcRepository extends ReactiveCrudRepository<ReconciliationItemEntity, UUID> {

    Flux<ReconciliationItemEntity> findByRunIdOrderByKindAscExternalIdAsc(UUID runId);
}
