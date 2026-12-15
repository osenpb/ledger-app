package com.osen.reconciliation.domain.bank;

import com.osen.reconciliation.domain.ledger.AccountMovement;
import java.util.List;

public record BankMatch(int matched, List<BankLine> missingInLedger, List<AccountMovement> unexpectedInLedger) {}
