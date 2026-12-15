package com.osen.reconciliation.application;

import java.math.BigDecimal;

/** Una operación tal como la conoce el sistema de origen. El monto se compara en valor absoluto. */
public record CoreItem(String externalId, String currency, BigDecimal amount) {}
