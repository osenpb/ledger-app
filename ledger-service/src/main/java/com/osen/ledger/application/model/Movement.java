package com.osen.ledger.application.model;

import com.osen.ledger.domain.account.NewAccount;
import java.math.BigDecimal;

public record Movement(NewAccount debit, NewAccount credit, BigDecimal amount) {}
