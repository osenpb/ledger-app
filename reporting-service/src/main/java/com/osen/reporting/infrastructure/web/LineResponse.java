package com.osen.reporting.infrastructure.web;

import com.osen.reporting.domain.Currencies;
import com.osen.reporting.domain.statement.StatementLine;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record LineResponse(String code, String name, String amount) {

    static LineResponse from(StatementLine line, String currency) {
        return new LineResponse(line.code(), line.name(), money(line.amount(), currency));
    }

    static List<LineResponse> from(List<StatementLine> lines, String currency) {
        return lines.stream().map(line -> from(line, currency)).toList();
    }

    static String money(BigDecimal amount, String currency) {
        return amount.setScale(Currencies.scale(currency), RoundingMode.HALF_EVEN)
                .toPlainString();
    }
}
