package com.osen.ledger.infrastructure.messaging;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "ledger.messaging.enabled", havingValue = "true")
public class BusinessEventsListener {

    private final BusinessEventsTopicHandler handler;

    public BusinessEventsListener(BusinessEventsTopicHandler handler) {
        this.handler = handler;
    }

    @KafkaListener(topics = "${ledger.messaging.events-topic}")
    public void on(String message) {
        handler.handle(message).block();
    }
}
