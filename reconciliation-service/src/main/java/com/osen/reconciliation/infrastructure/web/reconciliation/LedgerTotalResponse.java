package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.ledger.LedgerTotal;

public record LedgerTotalResponse(String externalId, String currency, String amount) {

    public static LedgerTotalResponse from(LedgerTotal total) {
        return new LedgerTotalResponse(
                total.externalId(), total.currency(), total.amount().toPlainString());
    }
}
