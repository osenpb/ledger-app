package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.application.port.DeadLetterReprocessor;
import com.osen.ledger.domain.exception.InvalidEntryException;
import java.util.List;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class TopicRouter implements DeadLetterReprocessor {

    private final List<TopicHandler> handlers;

    public TopicRouter(List<TopicHandler> handlers) {
        this.handlers = List.copyOf(handlers);
    }

    @Override
    public Mono<Void> handle(String topic, String payload) {
        return Mono.defer(() -> handlers.stream()
                .filter(handler -> handler.topic().equals(topic))
                .findFirst()
                .map(handler -> handler.handle(payload))
                .orElseGet(() -> Mono.error(new InvalidEntryException("no handler for topic " + topic))));
    }
}
