package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.bank.BankLine;
import java.time.LocalDate;

public record BankLineResponse(LocalDate date, String reference, String amount) {

    public static BankLineResponse from(BankLine line) {
        return new BankLineResponse(line.date(), line.reference(), line.amount().toPlainString());
    }
}
