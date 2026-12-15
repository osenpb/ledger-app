package com.osen.ledger.application.port;

import com.osen.ledger.domain.NewReconciliationItem;
import com.osen.ledger.domain.ReconciliationItem;
import com.osen.ledger.domain.ReconciliationRun;
import com.osen.ledger.domain.RunKind;
import com.osen.ledger.domain.RunSummary;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ReconciliationRepository {
    Mono<UUID> saveRun(
            RunKind kind,
            String sourceSystem,
            Instant from,
            Instant to,
            int matched,
            int coreItems,
            List<NewReconciliationItem> items);

    Flux<RunSummary> runs(int limit);

    Mono<ReconciliationRun> run(UUID id);

    Mono<ReconciliationItem> item(UUID id);

    Mono<ReconciliationItem> saveItem(ReconciliationItem item);
}
