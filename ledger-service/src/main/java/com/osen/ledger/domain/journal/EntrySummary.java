package com.osen.ledger.domain.journal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Resumen de un asiento para listados: una fila por moneda, con la suma de su Debe. */
public record EntrySummary(
        UUID id,
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        String currency,
        BigDecimal amount) {}
