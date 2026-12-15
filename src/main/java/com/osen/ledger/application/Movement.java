package com.osen.ledger.application;

import com.osen.ledger.domain.NewAccount;
import java.math.BigDecimal;

public record Movement(NewAccount debit, NewAccount credit, BigDecimal amount) {}
