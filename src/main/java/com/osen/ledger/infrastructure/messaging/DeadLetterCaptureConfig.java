package com.osen.ledger.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.KafkaListenerErrorHandler;

@Configuration
@ConditionalOnProperty(name = "ledger.messaging.enabled", havingValue = "true")
public class DeadLetterCaptureConfig {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterCapture.class);

    @Bean
    KafkaListenerErrorHandler deadLetterCaptureErrorHandler() {
        return (message, exception) -> {
            log.error("Could not store a dead letter, it stays in its .dlt topic: {}", message.getPayload(), exception);
            return null; // no hay @SendTo: el valor de retorno se ignora
        };
    }
}
