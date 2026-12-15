package com.osen.ledger.application.port;

import com.osen.ledger.domain.period.ClosedPeriod;
import java.time.Instant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PeriodRepository {
    /** Vacío mientras no haya ningún cierre. */
    Mono<Instant> closedThrough();

    Mono<ClosedPeriod> close(Instant through, String note);

    Flux<ClosedPeriod> list();
}
