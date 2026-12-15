package com.osen.reporting.domain.account;

import java.math.BigDecimal;

public record AccountBalance(Account account, BigDecimal debit, BigDecimal credit) {

    /** Positive when the account has the balance its type is expected to have. */
    public BigDecimal natural() {
        return account.type().debitNormal() ? debit.subtract(credit) : credit.subtract(debit);
    }
}
