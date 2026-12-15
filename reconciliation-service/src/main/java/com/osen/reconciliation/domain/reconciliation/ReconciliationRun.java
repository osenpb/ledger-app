package com.osen.reconciliation.domain.reconciliation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReconciliationRun(
        UUID id,
        RunKind kind,
        String sourceSystem,
        Instant from,
        Instant to,
        Instant createdAt,
        int matched,
        List<ReconciliationItem> items) {}
