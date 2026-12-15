package com.osen.reconciliation.domain.reconciliation;

import java.time.Instant;
import java.util.UUID;

public record RunSummary(
        UUID id,
        RunKind kind,
        String sourceSystem,
        Instant from,
        Instant to,
        Instant createdAt,
        int matched,
        long open,
        long resolved,
        long ignored) {}
