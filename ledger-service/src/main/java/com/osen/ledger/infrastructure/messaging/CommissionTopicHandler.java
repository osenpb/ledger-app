package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.application.service.CommissionBookkeeper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class CommissionTopicHandler implements TopicHandler {

    private final String topic;
    private final CommissionEventParser parser;
    private final CommissionBookkeeper bookkeeper;

    public CommissionTopicHandler(
            @Value("${ledger.messaging.commissions-topic}") String topic,
            CommissionEventParser parser,
            CommissionBookkeeper bookkeeper) {
        this.topic = topic;
        this.parser = parser;
        this.bookkeeper = bookkeeper;
    }

    @Override
    public String topic() {
        return topic;
    }

    @Override
    public Mono<Void> handle(String message) {
        return Mono.defer(() -> Mono.justOrEmpty(parser.parse(message)))
                .flatMap(bookkeeper::record)
                .then();
    }
}
