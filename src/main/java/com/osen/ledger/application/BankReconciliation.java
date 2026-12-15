package com.osen.ledger.application;

import com.osen.ledger.domain.AccountMovement;
import com.osen.ledger.domain.BankLine;
import java.util.List;

public record BankReconciliation(
        int matched, List<BankLine> missingInLedger, List<AccountMovement> unexpectedInLedger, String currency) {

    public boolean consistent() {
        return missingInLedger.isEmpty() && unexpectedInLedger.isEmpty();
    }
}
