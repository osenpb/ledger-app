package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.model.CoreItem;

public record CoreItemResponse(String externalId, String currency, String amount) {

    public static CoreItemResponse from(CoreItem item) {
        return new CoreItemResponse(
                item.externalId(), item.currency(), item.amount().toPlainString());
    }
}
