package com.osen.ledger.application.service;

import com.osen.ledger.application.port.DeadLetterRepository;
import com.osen.ledger.application.port.DeadLetterReprocessor;
import com.osen.ledger.domain.deadletter.DeadLetter;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import com.osen.ledger.domain.deadletter.NewDeadLetter;
import com.osen.ledger.domain.exception.ConflictException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.exception.NotFoundException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Mensajes que el consumidor no pudo contabilizar. Reprocesar vuelve a ejecutar el mismo procesamiento: como cada
 * asiento se identifica por el id de su operación, repetirlo es seguro (no se duplica).
 */
@Service
public class DeadLetterService {

    private static final int MAX_PAGE = 200;

    private final DeadLetterRepository repository;
    private final DeadLetterReprocessor reprocessor;

    public DeadLetterService(DeadLetterRepository repository, DeadLetterReprocessor reprocessor) {
        this.repository = repository;
        this.reprocessor = reprocessor;
    }

    public Mono<Void> record(NewDeadLetter letter) {
        return repository.insertIfAbsent(letter).then();
    }

    public Flux<DeadLetter> list(DeadLetterStatus status, int limit) {
        return repository.list(status, Math.clamp(limit, 1, MAX_PAGE));
    }

    public Mono<Long> pendingCount() {
        return repository.count(DeadLetterStatus.PENDING);
    }

    public Mono<DeadLetter> get(UUID id) {
        return repository.find(id).switchIfEmpty(Mono.error(() -> new NotFoundException("dead letter " + id)));
    }

    /** Si falla otra vez queda pendiente con el nuevo error; no lanza, para que quien reprocesa vea el motivo. */
    public Mono<DeadLetter> reprocess(UUID id) {
        return pending(id).flatMap(letter -> reprocessor
                .handle(letter.originalTopic(), letter.payload())
                .then(Mono.fromSupplier(() -> letter.reprocessed(Instant.now())))
                .onErrorResume(Exception.class, error -> Mono.just(letter.failed(reason(error))))
                .flatMap(repository::save));
    }

    public Mono<DeadLetter> discard(UUID id, String note) {
        return Mono.defer(() -> {
            if (note.isBlank()) {
                return Mono.error(new InvalidEntryException("a note is required to discard a message"));
            }
            return pending(id).flatMap(letter -> repository.save(letter.discarded(note.strip(), Instant.now())));
        });
    }

    private Mono<DeadLetter> pending(UUID id) {
        return get(id).flatMap(letter -> letter.status() == DeadLetterStatus.PENDING
                ? Mono.just(letter)
                : Mono.error(new ConflictException("dead letter " + id + " is already " + letter.status())));
    }

    private static String reason(Exception error) {
        return Objects.requireNonNullElse(error.getMessage(), error.getClass().getSimpleName());
    }
}
