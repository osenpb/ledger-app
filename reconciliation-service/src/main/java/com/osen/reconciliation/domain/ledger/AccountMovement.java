package com.osen.reconciliation.domain.ledger;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Un movimiento del ledger sobre la cuenta banco, con el mismo signo que el extracto (Debe suma, Haber resta). */
public record AccountMovement(UUID entryId, String externalId, Instant occurredAt, BigDecimal amount) {}
