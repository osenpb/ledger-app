package com.osen.ledger.infrastructure.web.posting;

import com.osen.ledger.domain.posting.BusinessEvent;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record EventRequest(
        @NotBlank @Size(max = 60) String sourceSystem,
        @NotBlank @Size(max = 120) String eventId,
        @NotBlank @Size(max = 80) String eventType,
        @NotNull Instant occurredAt,
        @NotNull @Digits(integer = 19, fraction = 8) BigDecimal amount,
        @NotNull @jakarta.validation.constraints.Pattern(regexp = "[A-Z]{3}") String currency,
        @Size(max = 255) String description,
        Map<String, String> attributes) {

    public BusinessEvent toDomain() {
        return new BusinessEvent(
                sourceSystem,
                eventId,
                eventType,
                occurredAt,
                amount,
                currency,
                description,
                Objects.requireNonNullElse(attributes, Map.of()));
    }
}
