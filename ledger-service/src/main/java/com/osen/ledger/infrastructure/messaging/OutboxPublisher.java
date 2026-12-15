package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.infrastructure.persistence.OutboxAdapter;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Envía a Kafka lo pendiente del outbox, en orden. Entrega al menos una vez: si cae entre el envío y la marca, o si hay
 * varias instancias, un mensaje puede repetirse, así que el consumidor debe ignorar un {@code entryId} ya visto.
 */
@Component
@ConditionalOnProperty(name = "ledger.messaging.enabled", havingValue = "true")
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final Duration PAUSE = Duration.ofMillis(500);
    private static final int BATCH = 100;

    private final OutboxAdapter outbox;
    private final KafkaTemplate<Object, Object> kafka;
    private final String entriesTopic;
    private final String accountsTopic;
    private Disposable polling;

    public OutboxPublisher(
            OutboxAdapter outbox,
            KafkaTemplate<Object, Object> kafka,
            @Value("${ledger.messaging.entries-topic}") String entriesTopic,
            @Value("${ledger.messaging.accounts-topic}") String accountsTopic) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.entriesTopic = entriesTopic;
        this.accountsTopic = accountsTopic;
    }

    @EventListener(ApplicationReadyEvent.class)
    void start() {
        polling = Mono.defer(this::publishPending)
                // Se detiene en el primer fallo para no adelantar mensajes; el siguiente ciclo reintenta.
                .doOnError(error -> log.warn("Could not publish the outbox: {}", error.getMessage()))
                .onErrorResume(error -> Mono.empty())
                .then(Mono.delay(PAUSE))
                .repeat()
                .subscribe();
    }

    @PreDestroy
    void stop() {
        if (polling != null) {
            polling.dispose();
        }
    }

    private Mono<Void> publishPending() {
        return outbox.pending(BATCH)
                .collectList()
                .flatMapIterable(batch -> batch)
                .concatMap(message -> send(message).then(outbox.markPublished(message.id())))
                .then();
    }

    // send() puede bloquear mientras Kafka no responde: fuera de los hilos de la API.
    private Mono<Void> send(OutboxAdapter.Pending message) {
        String topic = message.account() ? accountsTopic : entriesTopic;
        return Mono.defer(() -> Mono.fromFuture(kafka.send(topic, message.key(), message.payload())))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }
}
