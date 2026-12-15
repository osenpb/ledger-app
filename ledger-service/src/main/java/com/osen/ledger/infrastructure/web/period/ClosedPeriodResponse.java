package com.osen.ledger.infrastructure.web.period;

import com.osen.ledger.domain.period.ClosedPeriod;
import java.time.Instant;
import java.util.UUID;

public record ClosedPeriodResponse(UUID id, Instant closedThrough, Instant closedAt, String note) {

    public static ClosedPeriodResponse from(ClosedPeriod period) {
        return new ClosedPeriodResponse(period.id(), period.closedThrough(), period.closedAt(), period.note());
    }
}
