package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.infrastructure.persistence.entity.PeriodCloseEntity;
import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PeriodCloseR2dbcRepository extends ReactiveCrudRepository<PeriodCloseEntity, UUID> {

    Mono<PeriodCloseEntity> findFirstByOrderByClosedThroughDesc();

    Flux<PeriodCloseEntity> findAllByOrderByClosedThroughDesc();
}
