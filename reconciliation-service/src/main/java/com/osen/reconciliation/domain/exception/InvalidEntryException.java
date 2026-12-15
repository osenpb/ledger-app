package com.osen.reconciliation.domain.exception;

public final class InvalidEntryException extends LedgerException {

    private static final long serialVersionUID = 1L;

    public InvalidEntryException(String message) {
        super(message);
    }
}
