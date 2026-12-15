package com.osen.ledger.infrastructure.observability;

import com.osen.ledger.application.service.DeadLetterService;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.NullMarked;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.ReactiveHealthIndicator;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Muestra en {@code /actuator/health} cuántos mensajes esperan en el DLT. Siempre está UP: un mensaje pendiente no impide
 * contabilizar, pero conviene verlo. La alerta se hace sobre la métrica {@code ledger.dead_letters.pending}.
 */
@Component("deadLetters")
public class DeadLetterHealthIndicator implements ReactiveHealthIndicator {

    private final DeadLetterService letters;

    public DeadLetterHealthIndicator(DeadLetterService letters) {
        this.letters = letters;
    }

    @Override @NullMarked
    public Mono<Health> health() {
        return letters.pendingCount()
                .map(pending -> Health.up().withDetail("pending", pending).build())
                .onErrorResume(error -> Mono.just(Health.down(error).build()));
    }
}
