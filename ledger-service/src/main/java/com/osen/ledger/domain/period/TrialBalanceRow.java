package com.osen.ledger.domain.period;

import java.math.BigDecimal;
import java.util.UUID;

public record TrialBalanceRow(
        UUID accountId, String code, String name, String type, String currency, BigDecimal debit, BigDecimal credit) {}
