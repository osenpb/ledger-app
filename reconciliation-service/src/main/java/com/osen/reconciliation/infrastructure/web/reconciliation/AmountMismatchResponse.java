package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.model.AmountMismatch;

public record AmountMismatchResponse(String externalId, String currency, String coreAmount, String ledgerAmount) {

    public static AmountMismatchResponse from(AmountMismatch mismatch) {
        return new AmountMismatchResponse(
                mismatch.externalId(),
                mismatch.currency(),
                mismatch.coreAmount().toPlainString(),
                mismatch.ledgerAmount().toPlainString());
    }
}
