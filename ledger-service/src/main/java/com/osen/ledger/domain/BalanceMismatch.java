package com.osen.ledger.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record BalanceMismatch(UUID accountId, BigDecimal stored, BigDecimal computed) {}
