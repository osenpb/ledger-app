package com.osen.reconciliation.application.port;

import com.osen.reconciliation.domain.reconciliation.NewReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.ReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.ReconciliationRun;
import com.osen.reconciliation.domain.reconciliation.RunKind;
import com.osen.reconciliation.domain.reconciliation.RunSummary;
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
