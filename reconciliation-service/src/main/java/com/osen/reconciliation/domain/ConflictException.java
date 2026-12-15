package com.osen.reconciliation.domain;

public final class ConflictException extends LedgerException {

    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }
}
