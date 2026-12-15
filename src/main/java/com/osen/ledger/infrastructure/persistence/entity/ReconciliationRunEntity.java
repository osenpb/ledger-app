package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.RunKind;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("reconciliation_run")
public record ReconciliationRunEntity(
        @Id UUID id,
        RunKind runKind,
        String sourceSystem,
        Instant periodFrom,
        Instant periodTo,
        Instant createdAt,
        int matched,
        int coreItems) {}
