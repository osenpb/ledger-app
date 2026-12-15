package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.reconciliation.DiscrepancyKind;
import com.osen.reconciliation.domain.reconciliation.ItemStatus;
import com.osen.reconciliation.domain.reconciliation.ReconciliationItem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReconciliationItemResponse(
        UUID id,
        DiscrepancyKind kind,
        String externalId,
        String currency,
        String coreAmount,
        String ledgerAmount,
        ItemStatus status,
        String note,
        Instant resolvedAt) {

    public static ReconciliationItemResponse from(ReconciliationItem item) {
        return new ReconciliationItemResponse(
                item.id(),
                item.kind(),
                item.externalId(),
                item.currency(),
                plain(item.coreAmount()),
                plain(item.ledgerAmount()),
                item.status(),
                item.note(),
                item.resolvedAt());
    }

    private static String plain(BigDecimal amount) {
        return amount == null ? null : amount.toPlainString();
    }
}
