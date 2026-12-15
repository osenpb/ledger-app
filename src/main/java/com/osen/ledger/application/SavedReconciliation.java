package com.osen.ledger.application;

import java.util.UUID;

public record SavedReconciliation(UUID runId, Reconciliation result) {}
