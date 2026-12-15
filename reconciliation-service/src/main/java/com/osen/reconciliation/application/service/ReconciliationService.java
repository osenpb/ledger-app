package com.osen.reconciliation.application.service;

import com.osen.reconciliation.application.model.AmountMismatch;
import com.osen.reconciliation.application.model.CoreItem;
import com.osen.reconciliation.application.model.Reconciliation;
import com.osen.reconciliation.application.model.SavedReconciliation;
import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.application.port.ReconciliationRepository;
import com.osen.reconciliation.domain.Currencies;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import com.osen.reconciliation.domain.exception.NotFoundException;
import com.osen.reconciliation.domain.ledger.LedgerTotal;
import com.osen.reconciliation.domain.reconciliation.DiscrepancyKind;
import com.osen.reconciliation.domain.reconciliation.ItemStatus;
import com.osen.reconciliation.domain.reconciliation.NewReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.ReconciliationItem;
import com.osen.reconciliation.domain.reconciliation.ReconciliationRun;
import com.osen.reconciliation.domain.reconciliation.RunKind;
import com.osen.reconciliation.domain.reconciliation.RunSummary;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Compara lo que un sistema de origen dice haber enviado con lo que el ledger tiene contabilizado para ese sistema en
 * [from, to). La clave de emparejamiento es (id de operación, moneda).
 *
 * <p>El total del ledger por operación es neto: las reversas restan, y un asiento con {@code metadata.adjusts = <id>}
 * cuenta para la operación que corrige. Así corregir un asiento (reversa + ajuste) deja la operación emparejada con el
 * origen. Las operaciones del origen con monto cero se ignoran: no generan asiento.
 */
@Service
public class ReconciliationService {

    private static final int MAX_PAGE = 200;

    private final LedgerProjection ledger;
    private final ReconciliationRepository repository;

    public ReconciliationService(LedgerProjection ledger, ReconciliationRepository repository) {
        this.ledger = ledger;
        this.repository = repository;
    }

    public Mono<Reconciliation> reconcile(
            String sourceSystem, Instant from, Instant to, List<CoreItem> items, String eventType) {
        return Mono.defer(() -> {
            if (!from.isBefore(to)) {
                return Mono.error(new InvalidEntryException("'from' must be before 'to'"));
            }
            Map<OperationKey, CoreItem> core = index(items);
            return ledger.totals(sourceSystem, from, to, eventType)
                    .collectList()
                    .map(totals -> compare(core, totals));
        });
    }

    /** Concilia y guarda la corrida con cada diferencia como pendiente de resolver. */
    public Mono<SavedReconciliation> run(
            String sourceSystem, Instant from, Instant to, List<CoreItem> items, String eventType) {
        return reconcile(sourceSystem, from, to, items, eventType).flatMap(result -> repository
                .saveRun(RunKind.SOURCE, sourceSystem, from, to, result.matched(), items.size(), discrepancies(result))
                .map(id -> new SavedReconciliation(id, result)));
    }

    /** Fecha del último asiento recibido del ledger; vacío si aún no llegó ninguno. */
    public Mono<Instant> lastEntryPostedAt() {
        return ledger.lastPostedAt();
    }

    public Flux<RunSummary> runs(int limit) {
        return repository.runs(Math.clamp(limit, 1, MAX_PAGE));
    }

    public Mono<ReconciliationRun> get(UUID id) {
        return repository.run(id).switchIfEmpty(Mono.error(() -> new NotFoundException("reconciliation " + id)));
    }

    /** Marca una diferencia como resuelta o ignorada (siempre con una nota) o la reabre. No toca el ledger. */
    public Mono<ReconciliationItem> resolve(UUID itemId, ItemStatus status, String note) {
        return repository
                .item(itemId)
                .switchIfEmpty(Mono.error(() -> new NotFoundException("reconciliation item " + itemId)))
                .flatMap(item -> {
                    boolean blank = note == null || note.isBlank();
                    if (status != ItemStatus.OPEN && blank) {
                        return Mono.error(new InvalidEntryException("a note is required to mark an item as " + status));
                    }
                    Instant resolvedAt = status == ItemStatus.OPEN ? null : Instant.now();
                    return repository.saveItem(item.withResolution(status, blank ? null : note.strip(), resolvedAt));
                });
    }

    private static Map<OperationKey, CoreItem> index(List<CoreItem> items) {
        Map<OperationKey, CoreItem> core = new LinkedHashMap<>();
        for (CoreItem item : items) {
            if (item.amount().signum() == 0) {
                continue;
            }
            int scale = Currencies.scale(item.currency());
            if (item.amount().stripTrailingZeros().scale() > scale) {
                throw new InvalidEntryException(
                        item.currency() + " allows " + scale + " decimals (operation " + item.externalId() + ")");
            }
            CoreItem scaled = new CoreItem(
                    item.externalId(), item.currency(), item.amount().setScale(scale));
            if (core.put(new OperationKey(item.externalId(), item.currency()), scaled) != null) {
                throw new InvalidEntryException("operation " + item.externalId() + " (" + item.currency()
                        + ") appears more than once in the core list");
            }
        }
        return core;
    }

    private static Reconciliation compare(Map<OperationKey, CoreItem> core, List<LedgerTotal> totals) {
        Map<OperationKey, LedgerTotal> ledger = new LinkedHashMap<>();
        totals.forEach(total -> ledger.put(new OperationKey(total.externalId(), total.currency()), total));

        int matched = 0;
        List<CoreItem> missing = new ArrayList<>();
        List<AmountMismatch> mismatches = new ArrayList<>();
        for (Map.Entry<OperationKey, CoreItem> entry : core.entrySet()) {
            CoreItem item = entry.getValue();
            LedgerTotal total = ledger.get(entry.getKey());
            if (total == null) {
                missing.add(item);
            } else if (total.amount().compareTo(item.amount().abs()) != 0) {
                mismatches.add(new AmountMismatch(
                        item.externalId(), item.currency(), item.amount().abs(), total.amount()));
            } else {
                matched++;
            }
        }
        List<LedgerTotal> unexpected = ledger.entrySet().stream()
                .filter(entry -> !core.containsKey(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        return new Reconciliation(matched, missing, unexpected, mismatches);
    }

    private static List<NewReconciliationItem> discrepancies(Reconciliation result) {
        Stream<NewReconciliationItem> missing = result.missingInLedger().stream()
                .map(item -> new NewReconciliationItem(
                        DiscrepancyKind.MISSING,
                        item.externalId(),
                        item.currency(),
                        item.amount().abs(),
                        null));
        Stream<NewReconciliationItem> unexpected = result.unexpectedInLedger().stream()
                .map(total -> new NewReconciliationItem(
                        DiscrepancyKind.UNEXPECTED, total.externalId(), total.currency(), null, total.amount()));
        Stream<NewReconciliationItem> different = result.amountMismatches().stream()
                .map(item -> new NewReconciliationItem(
                        DiscrepancyKind.MISMATCH,
                        item.externalId(),
                        item.currency(),
                        item.coreAmount(),
                        item.ledgerAmount()));
        return Stream.of(missing, unexpected, different)
                .flatMap(Function.identity())
                .toList();
    }

    private record OperationKey(String externalId, String currency) {}
}
