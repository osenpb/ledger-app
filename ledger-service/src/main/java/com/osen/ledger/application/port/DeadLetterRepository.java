package com.osen.ledger.application.port;

import com.osen.ledger.domain.deadletter.DeadLetter;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import com.osen.ledger.domain.deadletter.NewDeadLetter;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DeadLetterRepository {
    Mono<DeadLetter> insertIfAbsent(NewDeadLetter letter);

    Mono<DeadLetter> find(UUID id);

    Flux<DeadLetter> list(DeadLetterStatus status, int limit);

    Mono<Long> count(DeadLetterStatus status);

    Mono<DeadLetter> save(DeadLetter letter);
}
