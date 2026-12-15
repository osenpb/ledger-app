package com.osen.ledger.application.port;

import com.osen.ledger.domain.journal.EntrySummary;
import com.osen.ledger.domain.journal.JournalEntry;
import com.osen.ledger.domain.journal.NewEntry;
import com.osen.ledger.domain.journal.PostedLine;
import com.osen.ledger.domain.period.StatementLine;
import com.osen.ledger.domain.period.TrialBalanceRow;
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

    Flux<TrialBalanceRow> trialBalance(Instant asOf);

    Flux<EntrySummary> recent(Instant before, int limit);
}
