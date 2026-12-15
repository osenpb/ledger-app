package com.osen.reconciliation.domain.ledger;

import java.math.BigDecimal;

/** Total que el ledger tiene contabilizado para una operación del sistema de origen (suma del Debe). */
public record LedgerTotal(String externalId, String currency, BigDecimal amount) {}
