package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.PeriodRepository;
import com.osen.ledger.domain.period.ClosedPeriod;
import com.osen.ledger.infrastructure.persistence.entity.PeriodCloseEntity;
import com.osen.ledger.infrastructure.persistence.repository.PeriodCloseR2dbcRepository;
import java.time.Instant;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class PeriodRepositoryAdapter implements PeriodRepository {

    private final PeriodCloseR2dbcRepository periods;

    public PeriodRepositoryAdapter(PeriodCloseR2dbcRepository periods) {
        this.periods = periods;
    }

    @Override
    public Mono<Instant> closedThrough() {
        return periods.findFirstByOrderByClosedThroughDesc().map(PeriodCloseEntity::closedThrough);
    }

    @Override
    public Mono<ClosedPeriod> close(Instant through, String note) {
        return periods.save(new PeriodCloseEntity(null, through, Instant.now(), note))
                .map(PeriodCloseEntity::toDomain);
    }

    @Override
    public Flux<ClosedPeriod> list() {
        return periods.findAllByOrderByClosedThroughDesc().map(PeriodCloseEntity::toDomain);
    }
}
