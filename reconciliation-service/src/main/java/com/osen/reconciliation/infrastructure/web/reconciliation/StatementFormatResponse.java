package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.bank.StatementFormat;

public record StatementFormatResponse(
        boolean saved,
        String delimiter,
        String dateColumn,
        String referenceColumn,
        String amountColumn,
        String creditColumn,
        String debitColumn,
        String dateFormat,
        String decimalSeparator,
        int skipRows) {

    public static StatementFormatResponse from(StatementFormat format, boolean saved) {
        return new StatementFormatResponse(
                saved,
                String.valueOf(format.delimiter()),
                format.dateColumn(),
                format.referenceColumn(),
                format.amountColumn(),
                format.creditColumn(),
                format.debitColumn(),
                format.dateFormat(),
                String.valueOf(format.decimalSeparator()),
                format.skipRows());
    }
}
