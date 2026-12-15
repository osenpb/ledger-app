package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.ledger.AccountMovement;
import java.time.Instant;
import java.util.UUID;

public record BankMovementResponse(UUID entryId, String externalId, Instant occurredAt, String amount) {

    public static BankMovementResponse from(AccountMovement movement) {
        return new BankMovementResponse(
                movement.entryId(),
                movement.externalId(),
                movement.occurredAt(),
                movement.amount().toPlainString());
    }
}
