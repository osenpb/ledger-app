package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.domain.PostedLine;
import com.osen.ledger.domain.Side;
import java.util.UUID;

public record LineResponse(UUID accountId, Side side, String amount, String balanceAfter) {

    public static LineResponse from(PostedLine posted) {
        return new LineResponse(
                posted.line().accountId(),
                posted.line().side(),
                posted.line().amount().toPlainString(),
                posted.balanceAfter().toPlainString());
    }
}
