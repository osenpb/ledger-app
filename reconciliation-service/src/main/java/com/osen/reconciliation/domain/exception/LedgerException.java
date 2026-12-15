package com.osen.reconciliation.domain.exception;

public abstract sealed class LedgerException extends RuntimeException
        permits InvalidEntryException, NotFoundException, ConflictException {

    private static final long serialVersionUID = 1L;

    protected LedgerException(String message) {
        super(message);
    }
}
