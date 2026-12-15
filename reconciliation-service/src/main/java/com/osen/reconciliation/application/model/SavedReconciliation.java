package com.osen.reconciliation.application.model;

import java.util.UUID;

public record SavedReconciliation(UUID runId, Reconciliation result) {}
