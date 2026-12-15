package com.osen.reconciliation.application;

import com.osen.reconciliation.domain.LedgerTotal;
import java.util.List;

public record Reconciliation(
        int matched,
        List<CoreItem> missingInLedger,
        List<LedgerTotal> unexpectedInLedger,
        List<AmountMismatch> amountMismatches) {

    public boolean consistent() {
        return missingInLedger.isEmpty() && unexpectedInLedger.isEmpty() && amountMismatches.isEmpty();
    }
}
