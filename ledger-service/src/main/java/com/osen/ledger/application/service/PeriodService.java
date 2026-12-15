package com.osen.ledger.application.service;

import com.osen.ledger.application.model.CurrencyTotal;
import com.osen.ledger.application.model.TrialBalance;
import com.osen.ledger.application.port.JournalRepository;
import com.osen.ledger.application.port.PeriodRepository;
import com.osen.ledger.domain.exception.ConflictException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.period.ClosedPeriod;
import com.osen.ledger.domain.period.TrialBalanceRow;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Cierra el ledger hasta una fecha: desde entonces no se aceptan asientos con {@code occurredAt} anterior. El cierre solo
 * avanza y no se deshace. Para corregir algo de un período cerrado se registra un asiento de ajuste con fecha actual.
 */
@Service
public class PeriodService {

    private final PeriodRepository periods;
    private final JournalRepository journal;

    public PeriodService(PeriodRepository periods, JournalRepository journal) {
        this.periods = periods;
        this.journal = journal;
    }

    public Flux<ClosedPeriod> list() {
        return periods.list();
    }

    public Mono<ClosedPeriod> close(Instant through, String note) {
        return Mono.defer(() -> {
            if (through.isAfter(Instant.now())) {
                return Mono.error(new InvalidEntryException("a period cannot be closed in the future"));
            }
            String trimmed = note == null || note.isBlank() ? null : note.strip();
            return periods.closedThrough()
                    .filter(closed -> !through.isAfter(closed))
                    .flatMap(closed -> Mono.<ClosedPeriod>error(
                            new ConflictException("the ledger is already closed through " + closed)))
                    .switchIfEmpty(Mono.defer(() -> periods.close(through, trimmed)));
        });
    }

    public Mono<TrialBalance> trialBalance(Instant asOf) {
        return journal.trialBalance(asOf).collectList().map(rows -> new TrialBalance(asOf, rows, totals(rows)));
    }

    private static List<CurrencyTotal> totals(List<TrialBalanceRow> rows) {
        Map<String, CurrencyTotal> totals = new TreeMap<>();
        for (TrialBalanceRow row : rows) {
            totals.merge(
                    row.currency(),
                    new CurrencyTotal(row.currency(), row.debit(), row.credit()),
                    (left, right) -> new CurrencyTotal(
                            left.currency(),
                            left.debit().add(right.debit()),
                            left.credit().add(right.credit())));
        }
        return List.copyOf(totals.values());
    }
}
