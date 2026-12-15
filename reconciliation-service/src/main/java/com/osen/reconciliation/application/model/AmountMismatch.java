package com.osen.reconciliation.application.model;

import java.math.BigDecimal;

public record AmountMismatch(String externalId, String currency, BigDecimal coreAmount, BigDecimal ledgerAmount) {}
