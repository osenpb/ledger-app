package com.osen.reconciliation.domain.reconciliation;

import java.math.BigDecimal;

public record NewReconciliationItem(
        DiscrepancyKind kind, String externalId, String currency, BigDecimal coreAmount, BigDecimal ledgerAmount) {}
