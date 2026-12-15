package com.osen.reconciliation.domain;

import java.util.List;

public record BankMatch(int matched, List<BankLine> missingInLedger, List<AccountMovement> unexpectedInLedger) {}
