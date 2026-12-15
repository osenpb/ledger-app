package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.application.service.DeadLetterService;
import com.osen.ledger.domain.deadletter.NewDeadLetter;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

/**
 * Guarda en la base lo que cae en los temas .dlt, para poder verlo y reprocesarlo desde la API. Si guardarlo falla solo
 * se registra: el mensaje sigue en el tema .dlt y no se pierde. (Un error aquí no puede ir a otro .dlt, o se capturaría
 * a sí mismo en bucle.)
 */
@Component
@ConditionalOnProperty(name = "ledger.messaging.enabled", havingValue = "true")
public class DeadLetterCapture {

    private final DeadLetterService letters;

    public DeadLetterCapture(DeadLetterService letters) {
        this.letters = letters;
    }

    @KafkaListener(
            topics = {"${ledger.messaging.commissions-topic}.dlt", "${ledger.messaging.events-topic}.dlt"},
            groupId = "ledger-dlt",
            errorHandler = "deadLetterCaptureErrorHandler")
    public void on(ConsumerRecord<String, String> record) {
        String originalTopic = header(record, KafkaHeaders.DLT_ORIGINAL_TOPIC);
        letters.record(new NewDeadLetter(
                        originalTopic != null ? originalTopic : record.topic().replaceFirst("\\.dlt$", ""),
                        record.key(),
                        record.value(),
                        header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE),
                        record.topic(),
                        record.partition(),
                        record.offset()))
                .block();
    }

    private static String header(ConsumerRecord<String, String> record, String name) {
        var header = record.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
