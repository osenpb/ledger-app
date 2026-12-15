package com.osen.ledger.application.model;

import java.math.BigDecimal;

public record CurrencyTotal(String currency, BigDecimal debit, BigDecimal credit) {

    public boolean balanced() {
        return debit.compareTo(credit) == 0;
    }
}
