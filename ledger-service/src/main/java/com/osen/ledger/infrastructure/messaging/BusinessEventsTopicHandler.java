package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.application.service.EventPostingService;
import com.osen.ledger.domain.posting.BusinessEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tema genérico para cualquier sistema de negocio. {@code eventId} debe ser el id de la operación en el sistema de
 * origen (el mismo con el que la lista al conciliar), no el id del mensaje. Mensaje:
 * {"sourceSystem","eventId","eventType","occurredAt","amount":"50.00","currency":"PEN","description"?,"attributes"?:{}}
 * Los errores de contenido (sin regla, cuenta desconocida, JSON inválido) van al .dlt sin reintentos.
 */
@Component
public class BusinessEventsTopicHandler implements TopicHandler {

    private final String topic;
    private final JsonMapper json;
    private final EventPostingService events;

    public BusinessEventsTopicHandler(
            @Value("${ledger.messaging.events-topic}") String topic, JsonMapper json, EventPostingService events) {
        this.topic = topic;
        this.json = json;
        this.events = events;
    }

    @Override
    public String topic() {
        return topic;
    }

    @Override
    public Mono<Void> handle(String message) {
        return Mono.fromSupplier(() -> parse(message)).flatMap(events::post).then();
    }

    private BusinessEvent parse(String message) {
        JsonNode node = json.readTree(message);
        JsonNode description = node.get("description");
        JsonNode attributes = node.get("attributes");
        Map<String, String> values = new HashMap<>();
        if (attributes != null && attributes.isObject()) {
            attributes
                    .properties()
                    .forEach(
                            entry -> values.put(entry.getKey(), entry.getValue().asString()));
        }
        return new BusinessEvent(
                text(node, "sourceSystem"),
                text(node, "eventId"),
                text(node, "eventType"),
                Instant.parse(text(node, "occurredAt")),
                new BigDecimal(text(node, "amount")),
                text(node, "currency"),
                description == null || description.isNull() ? null : description.asString(),
                values);
    }

    private static String text(JsonNode node, String field) {
        return node.required(field).asString();
    }
}
