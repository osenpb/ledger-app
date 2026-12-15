package com.osen.ledger.infrastructure.web.period;

import com.osen.ledger.application.model.TrialBalance;
import java.time.Instant;
import java.util.List;

public record TrialBalanceResponse(Instant asOf, List<TrialRowResponse> rows, List<CurrencyTotalResponse> totals) {

    public static TrialBalanceResponse from(TrialBalance balance) {
        return new TrialBalanceResponse(
                balance.asOf(),
                balance.rows().stream().map(TrialRowResponse::from).toList(),
                balance.totals().stream().map(CurrencyTotalResponse::from).toList());
    }
}
