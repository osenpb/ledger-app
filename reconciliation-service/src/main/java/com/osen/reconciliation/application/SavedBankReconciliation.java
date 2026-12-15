package com.osen.reconciliation.application;

import java.util.UUID;

public record SavedBankReconciliation(UUID runId, BankReconciliation result) {}
