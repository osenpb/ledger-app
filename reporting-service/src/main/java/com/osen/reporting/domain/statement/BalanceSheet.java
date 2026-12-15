package com.osen.reporting.domain.statement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record BalanceSheet(Instant asOf, List<CurrencySheet> currencies) {

    /**
     * Equity includes {@code currentEarnings}: revenue minus expenses up to the date, which the ledger does not close
     * into an equity account.
     */
    public record CurrencySheet(
            String currency,
            List<StatementLine> assets,
            List<StatementLine> liabilities,
            List<StatementLine> equity,
            BigDecimal currentEarnings,
            BigDecimal totalAssets,
            BigDecimal totalLiabilities,
            BigDecimal totalEquity,
            boolean balanced) {}
}
