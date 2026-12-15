package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.DeadLetterRepository;
import com.osen.ledger.domain.deadletter.DeadLetter;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import com.osen.ledger.domain.deadletter.NewDeadLetter;
import com.osen.ledger.infrastructure.persistence.entity.DeadLetterEntity;
import com.osen.ledger.infrastructure.persistence.repository.DeadLetterR2dbcRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class DeadLetterRepositoryAdapter implements DeadLetterRepository {

    private final DeadLetterR2dbcRepository letters;

    public DeadLetterRepositoryAdapter(DeadLetterR2dbcRepository letters) {
        this.letters = letters;
    }

    @Override
    public Mono<DeadLetter> insertIfAbsent(NewDeadLetter letter) {
        return letters.insertIfAbsent(
                        letter.originalTopic(),
                        letter.key(),
                        letter.payload(),
                        letter.error(),
                        letter.dltTopic(),
                        letter.dltPartition(),
                        letter.dltOffset())
                .map(DeadLetterEntity::toDomain);
    }

    @Override
    public Mono<DeadLetter> find(UUID id) {
        return letters.findById(id).map(DeadLetterEntity::toDomain);
    }

    @Override
    public Flux<DeadLetter> list(DeadLetterStatus status, int limit) {
        return letters.list(status == null ? null : status.name(), limit).map(DeadLetterEntity::toDomain);
    }

    @Override
    public Mono<Long> count(DeadLetterStatus status) {
        return letters.countByStatus(status.name());
    }

    @Override
    public Mono<DeadLetter> save(DeadLetter letter) {
        return letters.findById(letter.id())
                .switchIfEmpty(
                        Mono.error(() -> new IllegalStateException("dead letter " + letter.id() + " disappeared")))
                .flatMap(current -> letters.save(DeadLetterEntity.from(letter, current)))
                .map(DeadLetterEntity::toDomain);
    }
}
