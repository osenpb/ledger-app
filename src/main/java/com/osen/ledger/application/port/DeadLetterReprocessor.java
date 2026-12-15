package com.osen.ledger.application.port;

import reactor.core.publisher.Mono;

/** Vuelve a ejecutar el procesamiento que habría hecho el consumidor del tema original. */
public interface DeadLetterReprocessor {
    Mono<Void> handle(String topic, String payload);
}
