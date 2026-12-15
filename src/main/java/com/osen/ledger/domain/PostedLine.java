package com.osen.ledger.domain;

import java.math.BigDecimal;

public record PostedLine(Line line, BigDecimal balanceAfter) {}
