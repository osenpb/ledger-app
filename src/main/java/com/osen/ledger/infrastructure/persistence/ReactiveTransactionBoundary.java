package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.TransactionBoundary;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@Component
public class ReactiveTransactionBoundary implements TransactionBoundary {

    private final TransactionalOperator operator;

    public ReactiveTransactionBoundary(TransactionalOperator operator) {
        this.operator = operator;
    }

    @Override
    public <T> Mono<T> run(Supplier<Mono<T>> block) {
        return operator.transactional(Mono.defer(block));
    }
}
