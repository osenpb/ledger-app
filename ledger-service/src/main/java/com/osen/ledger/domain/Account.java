package com.osen.ledger.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record Account(
        UUID id,
        String code,
        String name,
        AccountType type,
        String currency,
        boolean allowsNegative,
        BigDecimal balance) {}
