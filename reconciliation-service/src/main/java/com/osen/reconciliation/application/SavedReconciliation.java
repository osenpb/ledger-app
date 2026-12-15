package com.osen.reconciliation.application;

import java.util.UUID;

public record SavedReconciliation(UUID runId, Reconciliation result) {}
