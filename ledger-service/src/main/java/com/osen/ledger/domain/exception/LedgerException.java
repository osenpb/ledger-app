package com.osen.ledger.domain.exception;

import java.io.Serial;

public abstract sealed class LedgerException extends RuntimeException
        permits InvalidEntryException, InsufficientFundsException, NotFoundException, ConflictException {

    @Serial
    private static final long serialVersionUID = 1L;

    protected LedgerException(String message) {
        super(message);
    }
}
