package com.osen.ledger.infrastructure.web.reconciliation;

import com.osen.ledger.domain.RunKind;
import com.osen.ledger.domain.RunSummary;
import java.time.Instant;
import java.util.UUID;

public record RunSummaryResponse(
        UUID id,
        RunKind kind,
        String sourceSystem,
        Instant from,
        Instant to,
        Instant createdAt,
        int matched,
        long open,
        long resolved,
        long ignored) {

    public static RunSummaryResponse from(RunSummary run) {
        return new RunSummaryResponse(
                run.id(),
                run.kind(),
                run.sourceSystem(),
                run.from(),
                run.to(),
                run.createdAt(),
                run.matched(),
                run.open(),
                run.resolved(),
                run.ignored());
    }
}
