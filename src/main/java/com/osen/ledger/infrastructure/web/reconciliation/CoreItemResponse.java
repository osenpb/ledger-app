package com.osen.ledger.infrastructure.web.reconciliation;

import com.osen.ledger.application.CoreItem;

public record CoreItemResponse(String externalId, String currency, String amount) {

    public static CoreItemResponse from(CoreItem item) {
        return new CoreItemResponse(
                item.externalId(), item.currency(), item.amount().toPlainString());
    }
}
