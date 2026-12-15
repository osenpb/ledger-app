package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.domain.exception.LedgerException;
import java.time.format.DateTimeParseException;
import java.util.stream.Stream;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import tools.jackson.core.JacksonException;

@Configuration
@ConditionalOnProperty(name = "ledger.messaging.enabled", havingValue = "true")
public class KafkaConsumerConfig {

    private static final String DLT_SUFFIX = ".dlt";

    @Bean
    KafkaAdmin.NewTopics ledgerTopics(
            @Value("${ledger.messaging.commissions-topic}") String commissions,
            @Value("${ledger.messaging.events-topic}") String events,
            @Value("${ledger.messaging.entries-topic}") String entries,
            @Value("${ledger.messaging.accounts-topic}") String accounts) {
        // entries y accounts son de salida: este servicio no los consume, así que no tienen DLT.
        return new KafkaAdmin.NewTopics(Stream.concat(
                        Stream.of(commissions, events).flatMap(topic -> Stream.of(topic, topic + DLT_SUFFIX)),
                        Stream.of(entries, accounts))
                .map(topic -> TopicBuilder.name(topic).partitions(3).replicas(1).build())
                .toArray(org.apache.kafka.clients.admin.NewTopic[]::new));
    }

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafka) {
        var recoverer = new DeadLetterPublishingRecoverer(
                kafka, (record, error) -> new TopicPartition(record.topic() + DLT_SUFFIX, record.partition()));
        var backOff = new ExponentialBackOffWithMaxRetries(4);
        backOff.setInitialInterval(1_000);
        backOff.setMultiplier(2.0);
        var handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(
                LedgerException.class,
                JacksonException.class,
                IllegalArgumentException.class,
                DateTimeParseException.class);
        return handler;
    }
}
