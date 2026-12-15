package com.osen.reporting.infrastructure.web;

import static com.osen.reporting.infrastructure.web.LineResponse.money;

import com.osen.reporting.domain.statement.BalanceSheet;
import java.time.Instant;
import java.util.List;

public record BalanceSheetResponse(Instant asOf, List<CurrencySheetResponse> currencies) {

    public record CurrencySheetResponse(
            String currency,
            List<LineResponse> assets,
            List<LineResponse> liabilities,
            List<LineResponse> equity,
            String currentEarnings,
            String totalAssets,
            String totalLiabilities,
            String totalEquity,
            boolean balanced) {}

    static BalanceSheetResponse from(BalanceSheet sheet) {
        return new BalanceSheetResponse(
                sheet.asOf(),
                sheet.currencies().stream()
                        .map(c -> new CurrencySheetResponse(
                                c.currency(),
                                LineResponse.from(c.assets(), c.currency()),
                                LineResponse.from(c.liabilities(), c.currency()),
                                LineResponse.from(c.equity(), c.currency()),
                                money(c.currentEarnings(), c.currency()),
                                money(c.totalAssets(), c.currency()),
                                money(c.totalLiabilities(), c.currency()),
                                money(c.totalEquity(), c.currency()),
                                c.balanced()))
                        .toList());
    }
}
