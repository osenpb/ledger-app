package com.osen.ledger.domain;

public abstract sealed class LedgerException extends RuntimeException
        permits InvalidEntryException, InsufficientFundsException, NotFoundException, ConflictException {

    private static final long serialVersionUID = 1L;

    protected LedgerException(String message) {
        super(message);
    }
}
