package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.model.BankReconciliation;
import com.osen.reconciliation.application.model.SavedBankReconciliation;
import java.util.List;
import java.util.UUID;

/** Montos con signo: positivo entra a la cuenta banco, negativo sale. */
public record BankReconciliationResponse(
        UUID runId,
        boolean consistent,
        int matched,
        String currency,
        List<BankLineResponse> missingInLedger,
        List<BankMovementResponse> unexpectedInLedger) {

    public static BankReconciliationResponse from(SavedBankReconciliation saved) {
        BankReconciliation result = saved.result();
        return new BankReconciliationResponse(
                saved.runId(),
                result.consistent(),
                result.matched(),
                result.currency(),
                result.missingInLedger().stream().map(BankLineResponse::from).toList(),
                result.unexpectedInLedger().stream()
                        .map(BankMovementResponse::from)
                        .toList());
    }
}
