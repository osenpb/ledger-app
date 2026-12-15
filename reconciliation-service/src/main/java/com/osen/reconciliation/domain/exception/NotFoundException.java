package com.osen.reconciliation.domain.exception;

public final class NotFoundException extends LedgerException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String what) {
        super(what + " not found");
    }
}
