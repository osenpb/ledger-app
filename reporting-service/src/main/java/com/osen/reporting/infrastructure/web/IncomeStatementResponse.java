package com.osen.reporting.infrastructure.web;

import static com.osen.reporting.infrastructure.web.LineResponse.money;

import com.osen.reporting.domain.statement.IncomeStatement;
import java.time.Instant;
import java.util.List;

public record IncomeStatementResponse(Instant from, Instant to, List<CurrencyResultResponse> currencies) {

    public record CurrencyResultResponse(
            String currency,
            List<LineResponse> revenue,
            List<LineResponse> expenses,
            String totalRevenue,
            String totalExpenses,
            String netIncome) {}

    static IncomeStatementResponse from(IncomeStatement statement) {
        return new IncomeStatementResponse(
                statement.from(),
                statement.to(),
                statement.currencies().stream()
                        .map(c -> new CurrencyResultResponse(
                                c.currency(),
                                LineResponse.from(c.revenue(), c.currency()),
                                LineResponse.from(c.expenses(), c.currency()),
                                money(c.totalRevenue(), c.currency()),
                                money(c.totalExpenses(), c.currency()),
                                money(c.netIncome(), c.currency())))
                        .toList());
    }
}
