package com.osen.reconciliation.application.model;

import java.util.UUID;

public record SavedBankReconciliation(UUID runId, BankReconciliation result) {}
