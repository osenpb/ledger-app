package com.osen.reconciliation.application.model;

import com.osen.reconciliation.domain.bank.BankLine;
import com.osen.reconciliation.domain.ledger.AccountMovement;
import java.util.List;

public record BankReconciliation(
        int matched, List<BankLine> missingInLedger, List<AccountMovement> unexpectedInLedger, String currency) {

    public boolean consistent() {
        return missingInLedger.isEmpty() && unexpectedInLedger.isEmpty();
    }
}
