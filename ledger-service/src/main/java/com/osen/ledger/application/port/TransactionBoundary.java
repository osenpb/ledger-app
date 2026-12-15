package com.osen.ledger.application.port;

import java.util.function.Supplier;
import reactor.core.publisher.Mono;

public interface TransactionBoundary {
    <T> Mono<T> run(Supplier<Mono<T>> block);
}
