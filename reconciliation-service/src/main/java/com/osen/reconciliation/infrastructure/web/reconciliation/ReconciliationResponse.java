package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.model.Reconciliation;
import com.osen.reconciliation.application.model.SavedReconciliation;
import java.util.List;
import java.util.UUID;

public record ReconciliationResponse(
        UUID runId,
        boolean consistent,
        int matched,
        List<CoreItemResponse> missingInLedger,
        List<LedgerTotalResponse> unexpectedInLedger,
        List<AmountMismatchResponse> amountMismatches) {

    public static ReconciliationResponse from(SavedReconciliation saved) {
        Reconciliation result = saved.result();
        return new ReconciliationResponse(
                saved.runId(),
                result.consistent(),
                result.matched(),
                result.missingInLedger().stream().map(CoreItemResponse::from).toList(),
                result.unexpectedInLedger().stream()
                        .map(LedgerTotalResponse::from)
                        .toList(),
                result.amountMismatches().stream()
                        .map(AmountMismatchResponse::from)
                        .toList());
    }
}
