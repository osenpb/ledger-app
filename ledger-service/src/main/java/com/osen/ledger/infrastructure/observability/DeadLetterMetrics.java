package com.osen.ledger.infrastructure.observability;

import com.osen.ledger.application.service.DeadLetterService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Expone {@code ledger.dead_letters.pending} como métrica, refrescada cada 15 s sin bloquear los hilos de la API. */
@Component
public class DeadLetterMetrics {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterMetrics.class);
    private static final Duration PERIOD = Duration.ofSeconds(15);

    private final DeadLetterService letters;
    private final AtomicLong pending = new AtomicLong();
    private Disposable polling;

    public DeadLetterMetrics(MeterRegistry registry, DeadLetterService letters) {
        this.letters = letters;
        Gauge.builder("ledger.dead_letters.pending", pending, AtomicLong::doubleValue)
                .description("Mensajes en el DLT que aún no se reprocesaron ni descartaron")
                .register(registry);
    }

    @PostConstruct
    void start() {
        polling = Flux.interval(Duration.ZERO, PERIOD)
                .concatMap(tick -> letters.pendingCount()
                        .doOnError(error -> log.warn("No se pudo leer el DLT pendiente: {}", error.getMessage()))
                        .onErrorResume(error -> Mono.empty()))
                .subscribe(pending::set);
    }

    @PreDestroy
    void stop() {
        if (polling != null) {
            polling.dispose();
        }
    }
}
