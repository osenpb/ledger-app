package com.osen.reconciliation.infrastructure.persistence.entity;

import com.osen.reconciliation.domain.reconciliation.DiscrepancyKind;
import com.osen.reconciliation.domain.reconciliation.ItemStatus;
import com.osen.reconciliation.domain.reconciliation.ReconciliationItem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("reconciliation_item")
public record ReconciliationItemEntity(
        @Id UUID id,
        UUID runId,
        DiscrepancyKind kind,
        String externalId,
        String currency,
        BigDecimal coreAmount,
        BigDecimal ledgerAmount,
        ItemStatus status,
        String note,
        Instant resolvedAt) {

    public ReconciliationItem toDomain() {
        return new ReconciliationItem(
                id, kind, externalId, currency, coreAmount, ledgerAmount, status, note, resolvedAt);
    }

    public ReconciliationItemEntity withResolution(ReconciliationItem item) {
        return new ReconciliationItemEntity(
                id,
                runId,
                kind,
                externalId,
                currency,
                coreAmount,
                ledgerAmount,
                item.status(),
                item.note(),
                item.resolvedAt());
    }
}
