package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.JournalRepository;
import com.osen.ledger.domain.AccountMovement;
import com.osen.ledger.domain.EntrySummary;
import com.osen.ledger.domain.JournalEntry;
import com.osen.ledger.domain.LedgerTotal;
import com.osen.ledger.domain.NewEntry;
import com.osen.ledger.domain.PostedLine;
import com.osen.ledger.domain.StatementLine;
import com.osen.ledger.domain.TrialBalanceRow;
import com.osen.ledger.infrastructure.persistence.entity.JournalEntryEntity;
import com.osen.ledger.infrastructure.persistence.entity.JournalLineEntity;
import com.osen.ledger.infrastructure.persistence.entity.Metadata;
import com.osen.ledger.infrastructure.persistence.repository.JournalEntryR2dbcRepository;
import com.osen.ledger.infrastructure.persistence.repository.JournalLineR2dbcRepository;
import com.osen.ledger.infrastructure.persistence.repository.TrialBalanceR2dbcRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class JournalRepositoryAdapter implements JournalRepository {

    private final JournalEntryR2dbcRepository entries;
    private final JournalLineR2dbcRepository journalLines;
    private final TrialBalanceR2dbcRepository trial;

    public JournalRepositoryAdapter(
            JournalEntryR2dbcRepository entries,
            JournalLineR2dbcRepository journalLines,
            TrialBalanceR2dbcRepository trial) {
        this.entries = entries;
        this.journalLines = journalLines;
        this.trial = trial;
    }

    @Override
    public Mono<UUID> insertIfAbsent(NewEntry request) {
        return entries.insertIfAbsent(
                request.sourceSystem(),
                request.externalId(),
                request.description(),
                request.occurredAt(),
                request.reversesEntryId(),
                Metadata.write(request.metadata()));
    }

    @Override
    public Mono<Void> insertLines(UUID entryId, List<PostedLine> lines) {
        return journalLines
                .saveAll(lines.stream()
                        .map(line -> JournalLineEntity.from(entryId, line))
                        .toList())
                .then();
    }

    @Override
    public Mono<JournalEntry> find(UUID id) {
        return entries.findById(id).flatMap(this::withLines);
    }

    @Override
    public Mono<JournalEntry> findBySource(String sourceSystem, String externalId) {
        return entries.findBySourceSystemAndExternalId(sourceSystem, externalId).flatMap(this::withLines);
    }

    @Override
    public Mono<Void> lock(UUID id) {
        return entries.lock(id).then();
    }

    @Override
    public Mono<Boolean> isReversed(UUID id) {
        return entries.existsByReversesEntryId(id);
    }

    @Override
    public Flux<StatementLine> statement(UUID accountId, long after, int limit) {
        return journalLines.statement(accountId, after, limit);
    }

    @Override
    public Flux<LedgerTotal> totals(String sourceSystem, Instant from, Instant to, String eventType) {
        return entries.totals(sourceSystem, from, to, eventType);
    }

    @Override
    public Flux<TrialBalanceRow> trialBalance(Instant asOf) {
        return trial.trialBalance(asOf);
    }

    @Override
    public Flux<EntrySummary> recent(Instant before, int limit) {
        return entries.recent(before, limit);
    }

    @Override
    public Flux<AccountMovement> movements(UUID accountId, Instant from, Instant to) {
        return journalLines.movements(accountId, from, to);
    }

    private Mono<JournalEntry> withLines(JournalEntryEntity entry) {
        return journalLines.findByEntryIdOrderById(entry.id()).collectList().map(entry::toDomain);
    }
}
