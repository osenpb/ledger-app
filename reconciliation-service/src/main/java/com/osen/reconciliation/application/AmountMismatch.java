package com.osen.reconciliation.application;

import java.math.BigDecimal;

public record AmountMismatch(String externalId, String currency, BigDecimal coreAmount, BigDecimal ledgerAmount) {}
