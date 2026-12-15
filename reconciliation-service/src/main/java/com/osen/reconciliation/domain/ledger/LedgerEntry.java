package com.osen.reconciliation.domain.ledger;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Un asiento del ledger, tal como lo publicó. */
public record LedgerEntry(
        UUID id,
        String sourceSystem,
        String externalId,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        Map<String, String> metadata,
        List<Line> lines) {

    public record Line(Account account, String side, BigDecimal amount) {}
}
