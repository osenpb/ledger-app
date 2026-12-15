package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.application.model.CommissionFact;
import com.osen.ledger.application.model.CommissionFactType;
import com.osen.ledger.domain.exception.InvalidEntryException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class CommissionEventParser {

    private static final int SCHEMA_VERSION = 1;

    private final JsonMapper json;

    public CommissionEventParser(JsonMapper json) {
        this.json = json;
    }

    /** Vacío para los eventos que no mueven dinero. */
    public Optional<CommissionFact> parse(String message) {
        JsonNode envelope = json.readTree(message);
        int version = envelope.required("schemaVersion").asInt();
        if (version != SCHEMA_VERSION) {
            throw new InvalidEntryException("unsupported schema version " + version);
        }
        return switch (text(envelope, "eventType")) {
            case "CommissionAccrued" -> Optional.of(fact(envelope, CommissionFactType.ACCRUED, "amount"));
            case "CommissionReversed" -> Optional.of(fact(envelope, CommissionFactType.REVERSED, "amount"));
            case "SettlementPaid" -> Optional.of(fact(envelope, CommissionFactType.SETTLEMENT_PAID, "total"));
            default -> Optional.empty();
        };
    }

    private static CommissionFact fact(JsonNode envelope, CommissionFactType type, String amountField) {
        JsonNode payload = envelope.required("payload");
        JsonNode money = payload.required(amountField);
        return new CommissionFact(
                UUID.fromString(text(envelope, "aggregateId")),
                UUID.fromString(text(envelope, "eventId")),
                type,
                UUID.fromString(text(payload, "participantId")),
                new BigDecimal(text(money, "amount")),
                text(money, "currency"),
                Instant.parse(text(payload, "occurredAt")));
    }

    private static String text(JsonNode node, String field) {
        return node.required(field).asString();
    }
}
