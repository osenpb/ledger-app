package com.osen.ledger.application.port;

import com.osen.ledger.domain.AccountMovement;
import com.osen.ledger.domain.EntrySummary;
import com.osen.ledger.domain.JournalEntry;
import com.osen.ledger.domain.LedgerTotal;
import com.osen.ledger.domain.NewEntry;
import com.osen.ledger.domain.PostedLine;
import com.osen.ledger.domain.StatementLine;
import com.osen.ledger.domain.TrialBalanceRow;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface JournalRepository {
    /** Vacío si ya existe un asiento con ese sistema e id de origen. */
    Mono<UUID> insertIfAbsent(NewEntry request);

    Mono<Void> insertLines(UUID entryId, List<PostedLine> lines);

    Mono<JournalEntry> find(UUID id);

    Mono<JournalEntry> findBySource(String sourceSystem, String externalId);

    Mono<Void> lock(UUID id);

    Mono<Boolean> isReversed(UUID id);

    Flux<StatementLine> statement(UUID accountId, long after, int limit);

    Flux<LedgerTotal> totals(String sourceSystem, Instant from, Instant to, String eventType);

    Flux<TrialBalanceRow> trialBalance(Instant asOf);

    Flux<EntrySummary> recent(Instant before, int limit);

    Flux<AccountMovement> movements(UUID accountId, Instant from, Instant to);
}
