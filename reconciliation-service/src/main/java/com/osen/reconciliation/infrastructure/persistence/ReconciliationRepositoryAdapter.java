package com.osen.reconciliation.infrastructure.persistence;

import com.osen.reconciliation.application.port.ReconciliationRepository;
import com.osen.reconciliation.domain.reconciliation.ItemStatus;
import com.osen.reconciliation.domain.reconciliation.NewReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.ReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.ReconciliationRun;
import com.osen.reconciliation.domain.reconciliation.RunKind;
import com.osen.reconciliation.domain.reconciliation.RunSummary;
import com.osen.reconciliation.infrastructure.persistence.entity.ReconciliationItemEntity;
import com.osen.reconciliation.infrastructure.persistence.entity.ReconciliationRunEntity;
import com.osen.reconciliation.infrastructure.persistence.repository.ReconciliationItemR2dbcRepository;
import com.osen.reconciliation.infrastructure.persistence.repository.ReconciliationRunR2dbcRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class ReconciliationRepositoryAdapter implements ReconciliationRepository {

    private final ReconciliationRunR2dbcRepository runs;
    private final ReconciliationItemR2dbcRepository items;

    public ReconciliationRepositoryAdapter(
            ReconciliationRunR2dbcRepository runs, ReconciliationItemR2dbcRepository items) {
        this.runs = runs;
        this.items = items;
    }

    @Override
    public Mono<UUID> saveRun(
            RunKind kind,
            String sourceSystem,
            Instant from,
            Instant to,
            int matched,
            int coreItems,
            List<NewReconciliationItem> found) {
        var run = new ReconciliationRunEntity(null, kind, sourceSystem, from, to, Instant.now(), matched, coreItems);
        return runs.save(run).flatMap(saved -> items.saveAll(
                        found.stream().map(item -> toEntity(saved.id(), item)).toList())
                .then(Mono.just(saved.id())));
    }

    @Override
    public Flux<RunSummary> runs(int limit) {
        return runs.summaries(limit);
    }

    @Override
    public Mono<ReconciliationRun> run(UUID id) {
        return runs.findById(id).flatMap(run -> items.findByRunIdOrderByKindAscExternalIdAsc(id)
                .map(ReconciliationItemEntity::toDomain)
                .collectList()
                .map(found -> new ReconciliationRun(
                        id,
                        run.runKind(),
                        run.sourceSystem(),
                        run.periodFrom(),
                        run.periodTo(),
                        run.createdAt(),
                        run.matched(),
                        found)));
    }

    @Override
    public Mono<ReconciliationItem> item(UUID id) {
        return items.findById(id).map(ReconciliationItemEntity::toDomain);
    }

    @Override
    public Mono<ReconciliationItem> saveItem(ReconciliationItem item) {
        return items.findById(item.id())
                .switchIfEmpty(Mono.error(() -> new IllegalStateException("item " + item.id() + " disappeared")))
                .flatMap(current -> items.save(current.withResolution(item)))
                .map(ReconciliationItemEntity::toDomain);
    }

    private static ReconciliationItemEntity toEntity(UUID runId, NewReconciliationItem item) {
        return new ReconciliationItemEntity(
                null,
                runId,
                item.kind(),
                item.externalId(),
                item.currency(),
                item.coreAmount(),
                item.ledgerAmount(),
                ItemStatus.OPEN,
                null,
                null);
    }
}
