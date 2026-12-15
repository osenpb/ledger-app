package com.osen.reconciliation.infrastructure.messaging;

import java.util.stream.Stream;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

@Configuration
public class KafkaConfig {

    private static final String DLT_SUFFIX = ".reconciliation.dlt";

    @Bean
    KafkaAdmin.NewTopics topics(
            @Value("${reconciliation.topics.entries}") String entries,
            @Value("${reconciliation.topics.accounts}") String accounts) {
        return new KafkaAdmin.NewTopics(Stream.of(entries, accounts)
                .flatMap(topic -> Stream.of(topic, topic + DLT_SUFFIX))
                .map(topic -> TopicBuilder.name(topic).partitions(3).replicas(1).build())
                .toArray(NewTopic[]::new));
    }

    // Un fallo pasajero (base caída) se reintenta sin fin: saltarse un asiento dejaría la copia mal sin avisar.
    // Solo un mensaje ilegible se aparta al DLT.
    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafka) {
        var recoverer = new DeadLetterPublishingRecoverer(
                kafka, (record, error) -> new TopicPartition(record.topic() + DLT_SUFFIX, record.partition()));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(2_000, FixedBackOff.UNLIMITED_ATTEMPTS));
        handler.addNotRetryableExceptions(
                JacksonException.class, IllegalArgumentException.class, NullPointerException.class);
        return handler;
    }
}
