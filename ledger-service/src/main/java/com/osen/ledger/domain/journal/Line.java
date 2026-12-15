package com.osen.ledger.domain.journal;

import java.math.BigDecimal;
import java.util.UUID;

public record Line(UUID accountId, Side side, BigDecimal amount) {

    public Line withAmount(BigDecimal newAmount) {
        return new Line(accountId, side, newAmount);
    }

    public Line reversed() {
        return new Line(accountId, side.opposite(), amount);
    }
}
