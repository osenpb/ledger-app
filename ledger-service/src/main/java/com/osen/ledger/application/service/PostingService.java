package com.osen.ledger.application.service;

import com.osen.ledger.application.model.PostingResult;
import com.osen.ledger.application.model.ReversalCommand;
import com.osen.ledger.application.port.AccountRepository;
import com.osen.ledger.application.port.EntryEvents;
import com.osen.ledger.application.port.JournalRepository;
import com.osen.ledger.application.port.Outbox;
import com.osen.ledger.application.port.PeriodRepository;
import com.osen.ledger.application.port.TransactionBoundary;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.exception.ConflictException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.exception.NotFoundException;
import com.osen.ledger.domain.journal.EntrySummary;
import com.osen.ledger.domain.journal.JournalEntry;
import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.NewEntry;
import com.osen.ledger.domain.journal.Posting;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class PostingService {

    private static final int MAX_PAGE = 200;

    private final AccountRepository accounts;
    private final JournalRepository journal;
    private final TransactionBoundary transaction;
    private final EntryEvents events;
    private final PeriodRepository periods;
    private final Outbox outbox;

    public PostingService(
            AccountRepository accounts,
            JournalRepository journal,
            TransactionBoundary transaction,
            EntryEvents events,
            PeriodRepository periods,
            Outbox outbox) {
        this.accounts = accounts;
        this.journal = journal;
        this.transaction = transaction;
        this.events = events;
        this.periods = periods;
        this.outbox = outbox;
    }

    public Mono<PostingResult> post(NewEntry request) {
        return transaction.run(() -> write(normalized(request))).doOnNext(this::announce);
    }

    public Mono<PostingResult> reverse(UUID entryId, ReversalCommand command) {
        return transaction
                .run(() -> journal.lock(entryId)
                        .then(Mono.defer(() -> get(entryId)))
                        .flatMap(original -> writeReversal(original, command)))
                .doOnNext(this::announce);
    }

    public Flux<EntrySummary> recent(Instant before, int limit) {
        return journal.recent(before, Math.clamp(limit, 1, MAX_PAGE));
    }

    public Mono<JournalEntry> findBySource(String sourceSystem, String externalId) {
        return journal.findBySource(sourceSystem, externalId)
                .switchIfEmpty(Mono.error(() -> new NotFoundException("entry " + sourceSystem + "/" + externalId)));
    }

    public Mono<JournalEntry> get(UUID id) {
        return journal.find(id).switchIfEmpty(Mono.error(() -> new NotFoundException("entry " + id)));
    }

    private Mono<PostingResult> writeReversal(JournalEntry original, ReversalCommand command) {
        NewEntry request = normalized(new NewEntry(
                Objects.requireNonNullElse(command.sourceSystem(), original.sourceSystem()),
                Objects.requireNonNullElse(command.externalId(), "reversal:" + original.id()),
                command.description(),
                command.occurredAt(),
                original.lines().stream()
                        .map(posted -> posted.line().reversed())
                        .toList(),
                original.id(),
                Map.of()));

        return journal.findBySource(request.sourceSystem(), request.externalId())
                .map(existing -> replay(existing, request))
                .switchIfEmpty(Mono.defer(() -> {
                    if (original.reversesEntryId() != null) {
                        return Mono.error(new InvalidEntryException("a reversal cannot be reversed"));
                    }
                    return journal.isReversed(original.id())
                            .flatMap(reversed -> reversed
                                    ? Mono.error(
                                            new ConflictException("entry " + original.id() + " is already reversed"))
                                    : write(request));
                }));
    }

    private Mono<PostingResult> write(NewEntry request) {
        return journal.insertIfAbsent(request)
                .flatMap(id -> fill(id, request))
                .switchIfEmpty(Mono.defer(() -> journal.findBySource(request.sourceSystem(), request.externalId())
                        .map(existing -> replay(existing, request))));
    }

    private Mono<PostingResult> fill(UUID id, NewEntry request) {
        // Después del reenvío: repetir un asiento viejo sigue devolviendo el existente. Si falla, se revierte la
        // transacción.
        Mono<Void> openPeriod = periods.closedThrough()
                .filter(closed -> request.occurredAt().isBefore(closed))
                .flatMap(closed -> Mono.error(new ConflictException(
                        "the period is closed through " + closed + ": post an adjustment dated after it")));
        Set<UUID> ids = request.lines().stream().map(Line::accountId).collect(Collectors.toSet());

        return openPeriod
                .then(Mono.defer(() -> accounts.lock(ids).collectMap(Account::id)))
                .flatMap(locked -> {
                    Posting posting = Posting.of(request.lines(), locked);
                    return journal.insertLines(id, posting.lines())
                            .then(Flux.fromIterable(posting.balances().entrySet())
                                    .concatMap(balance -> accounts.updateBalance(balance.getKey(), balance.getValue()))
                                    .then())
                            .then(Mono.defer(() -> get(id)))
                            .flatMap(entry -> outbox.add(entry, locked).thenReturn(new PostingResult(entry, false)));
                });
    }

    // Solo lo nuevo, y solo con la transacción ya confirmada: un reenvío o un rollback no se anuncian.
    private void announce(PostingResult result) {
        if (!result.replayed()) {
            events.announce(result.entry());
        }
    }

    private static PostingResult replay(JournalEntry existing, NewEntry request) {
        if (!existing.matches(request)) {
            throw new ConflictException(
                    request.sourceSystem() + "/" + request.externalId() + " was already used with different content");
        }
        return new PostingResult(existing, true);
    }

    private static NewEntry normalized(NewEntry request) {
        return request.withOccurredAt(request.occurredAt().truncatedTo(ChronoUnit.MICROS));
    }
}
