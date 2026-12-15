package com.osen.ledger.domain.exception;

public final class ConflictException extends LedgerException {

    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }
}
