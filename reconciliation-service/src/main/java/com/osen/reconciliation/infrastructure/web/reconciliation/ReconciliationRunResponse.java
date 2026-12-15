package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.reconciliation.ReconciliationRun;
import com.osen.reconciliation.domain.reconciliation.RunKind;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReconciliationRunResponse(
        UUID id,
        RunKind kind,
        String sourceSystem,
        Instant from,
        Instant to,
        Instant createdAt,
        int matched,
        List<ReconciliationItemResponse> items) {

    public static ReconciliationRunResponse from(ReconciliationRun run) {
        return new ReconciliationRunResponse(
                run.id(),
                run.kind(),
                run.sourceSystem(),
                run.from(),
                run.to(),
                run.createdAt(),
                run.matched(),
                run.items().stream().map(ReconciliationItemResponse::from).toList());
    }
}
