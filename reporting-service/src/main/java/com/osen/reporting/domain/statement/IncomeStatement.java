package com.osen.reporting.domain.statement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record IncomeStatement(Instant from, Instant to, List<CurrencyResult> currencies) {

    public record CurrencyResult(
            String currency,
            List<StatementLine> revenue,
            List<StatementLine> expenses,
            BigDecimal totalRevenue,
            BigDecimal totalExpenses,
            BigDecimal netIncome) {}
}
