package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.domain.journal.Line;
import com.osen.ledger.domain.journal.Side;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

public record LineRequest(
        @NotNull UUID accountId,
        @NotNull Side side,
        @NotNull @Positive @Digits(integer = 19, fraction = 8) BigDecimal amount) {

    public Line toDomain() {
        return new Line(accountId, side, amount);
    }
}
