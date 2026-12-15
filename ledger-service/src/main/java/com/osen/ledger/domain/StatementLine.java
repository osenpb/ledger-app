package com.osen.ledger.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StatementLine(
        long id,
        UUID entryId,
        String description,
        Instant occurredAt,
        Side side,
        BigDecimal amount,
        BigDecimal balanceAfter) {}
