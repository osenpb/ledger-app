package com.osen.reconciliation.application;

import com.osen.reconciliation.domain.AccountMovement;
import com.osen.reconciliation.domain.BankLine;
import java.util.List;

public record BankReconciliation(
        int matched, List<BankLine> missingInLedger, List<AccountMovement> unexpectedInLedger, String currency) {

    public boolean consistent() {
        return missingInLedger.isEmpty() && unexpectedInLedger.isEmpty();
    }
}
