package com.osen.ledger.infrastructure.web.reconciliation;

import com.osen.ledger.domain.LedgerTotal;

public record LedgerTotalResponse(String externalId, String currency, String amount) {

    public static LedgerTotalResponse from(LedgerTotal total) {
        return new LedgerTotalResponse(
                total.externalId(), total.currency(), total.amount().toPlainString());
    }
}
