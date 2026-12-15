package com.osen.ledger.domain.journal;

import java.math.BigDecimal;

public record PostedLine(Line line, BigDecimal balanceAfter) {}
