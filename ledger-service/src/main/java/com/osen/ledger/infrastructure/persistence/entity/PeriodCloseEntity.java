package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.period.ClosedPeriod;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("period_close")
public record PeriodCloseEntity(@Id UUID id, Instant closedThrough, Instant closedAt, String note) {

    public ClosedPeriod toDomain() {
        return new ClosedPeriod(id, closedThrough, closedAt, note);
    }
}
