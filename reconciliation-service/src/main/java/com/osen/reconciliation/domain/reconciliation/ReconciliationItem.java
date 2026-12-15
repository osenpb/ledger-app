package com.osen.reconciliation.domain.reconciliation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReconciliationItem(
        UUID id,
        DiscrepancyKind kind,
        String externalId,
        String currency,
        BigDecimal coreAmount,
        BigDecimal ledgerAmount,
        ItemStatus status,
        String note,
        Instant resolvedAt) {

    public ReconciliationItem withResolution(ItemStatus newStatus, String newNote, Instant at) {
        return new ReconciliationItem(id, kind, externalId, currency, coreAmount, ledgerAmount, newStatus, newNote, at);
    }
}
