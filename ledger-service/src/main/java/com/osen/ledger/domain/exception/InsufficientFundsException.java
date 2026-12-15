package com.osen.ledger.domain.exception;

public final class InsufficientFundsException extends LedgerException {

    private static final long serialVersionUID = 1L;

    public InsufficientFundsException(String accountCode) {
        super("insufficient funds in account " + accountCode);
    }
}
