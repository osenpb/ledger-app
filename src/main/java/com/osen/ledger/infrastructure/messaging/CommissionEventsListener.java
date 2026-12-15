package com.osen.ledger.infrastructure.messaging;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "ledger.messaging.enabled", havingValue = "true")
public class CommissionEventsListener {

    private final CommissionTopicHandler handler;

    public CommissionEventsListener(CommissionTopicHandler handler) {
        this.handler = handler;
    }

    @KafkaListener(topics = "${ledger.messaging.commissions-topic}")
    public void on(String message) {
        handler.handle(message).block();
    }
}
