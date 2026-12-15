package com.osen.reconciliation.infrastructure.web.reconciliation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/** Con {@code eventType} solo se comparan las operaciones de ese tipo ({@code factType} o {@code eventType}). */
public record ReconciliationRequest(
        @NotBlank @Size(max = 60) String sourceSystem,
        @NotNull Instant from,
        @NotNull Instant to,
        @Size(max = 80) String eventType,
        @NotNull @Size(max = 20000) List<@NotNull @Valid CoreItemRequest> items) {}
