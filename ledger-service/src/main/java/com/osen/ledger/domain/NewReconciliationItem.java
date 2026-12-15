package com.osen.ledger.domain;

import java.math.BigDecimal;

public record NewReconciliationItem(
        DiscrepancyKind kind, String externalId, String currency, BigDecimal coreAmount, BigDecimal ledgerAmount) {}
