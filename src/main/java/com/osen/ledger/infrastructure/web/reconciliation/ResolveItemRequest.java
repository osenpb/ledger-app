package com.osen.ledger.infrastructure.web.reconciliation;

import com.osen.ledger.domain.ItemStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveItemRequest(@NotNull ItemStatus status, @Size(max = 500) String note) {}
