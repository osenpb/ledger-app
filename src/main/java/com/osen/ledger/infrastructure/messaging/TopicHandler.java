package com.osen.ledger.infrastructure.messaging;

import reactor.core.publisher.Mono;

/** Qué hacer con un mensaje de un tema. Lo usan el consumidor y el reproceso de mensajes fallidos. */
public interface TopicHandler {
    String topic();

    Mono<Void> handle(String message);
}
