package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.domain.journal.Side;
import com.osen.ledger.domain.period.StatementLine;
import java.time.Instant;
import java.util.UUID;

public record StatementLineResponse(
        long id, UUID entryId, String description, Instant occurredAt, Side side, String amount, String balanceAfter) {

    public static StatementLineResponse from(StatementLine line) {
        return new StatementLineResponse(
                line.id(),
                line.entryId(),
                line.description(),
                line.occurredAt(),
                line.side(),
                line.amount().toPlainString(),
                line.balanceAfter().toPlainString());
    }
}
