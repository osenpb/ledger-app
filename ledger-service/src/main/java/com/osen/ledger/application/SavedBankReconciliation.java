package com.osen.ledger.application;

import java.util.UUID;

public record SavedBankReconciliation(UUID runId, BankReconciliation result) {}
