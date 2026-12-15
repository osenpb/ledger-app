package com.osen.reconciliation.domain.bank;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Una línea del extracto del banco. El monto lleva signo: positivo entra a la cuenta, negativo sale. */
public record BankLine(LocalDate date, String reference, BigDecimal amount) {

    public BankLine withAmount(BigDecimal newAmount) {
        return new BankLine(date, reference, newAmount);
    }
}
