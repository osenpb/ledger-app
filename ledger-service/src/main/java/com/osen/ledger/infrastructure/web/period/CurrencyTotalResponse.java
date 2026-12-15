package com.osen.ledger.infrastructure.web.period;

import com.osen.ledger.application.model.CurrencyTotal;
import com.osen.ledger.domain.Currencies;

public record CurrencyTotalResponse(String currency, String debit, String credit, boolean balanced) {

    public static CurrencyTotalResponse from(CurrencyTotal total) {
        int scale = Currencies.scale(total.currency());
        return new CurrencyTotalResponse(
                total.currency(),
                total.debit().setScale(scale).toPlainString(),
                total.credit().setScale(scale).toPlainString(),
                total.balanced());
    }
}
