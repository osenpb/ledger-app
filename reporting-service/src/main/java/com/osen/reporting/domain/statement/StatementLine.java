package com.osen.reporting.domain.statement;

import java.math.BigDecimal;

public record StatementLine(String code, String name, BigDecimal amount) {}
