package com.osen.ledger.domain.posting;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Un hecho de negocio de un sistema de origen. El monto negativo invierte los lados de la regla. */
public record BusinessEvent(
        String sourceSystem,
        String eventId,
        String eventType,
        Instant occurredAt,
        BigDecimal amount,
        String currency,
        String description,
        Map<String, String> attributes) {}
