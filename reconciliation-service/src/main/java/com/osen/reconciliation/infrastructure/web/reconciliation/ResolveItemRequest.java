package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.reconciliation.ItemStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveItemRequest(@NotNull ItemStatus status, @Size(max = 500) String note) {}
