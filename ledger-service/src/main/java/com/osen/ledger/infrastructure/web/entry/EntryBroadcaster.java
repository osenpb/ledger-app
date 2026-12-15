package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.application.port.EntryEvents;
import com.osen.ledger.domain.journal.JournalEntry;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * Reparte los asientos nuevos a los clientes SSE conectados a esta instancia. Es en memoria: con varias instancias cada
 * una solo anunciaría lo que contabilizó ella (haría falta Redis pub/sub o LISTEN/NOTIFY). Un cliente lento pierde
 * avisos en vez de frenar la contabilización; el front se resincroniza al reconectar.
 */
@Component
public class EntryBroadcaster implements EntryEvents {

    private final Sinks.Many<EntryNotice> sink = Sinks.many().multicast().directBestEffort();

    @Override
    public void announce(JournalEntry entry) {
        // El sink no admite emisores concurrentes sin serializar.
        synchronized (sink) {
            sink.tryEmitNext(EntryNotice.from(entry));
        }
    }

    public Flux<EntryNotice> stream() {
        return sink.asFlux();
    }

    public int subscribers() {
        return sink.currentSubscriberCount();
    }
}
