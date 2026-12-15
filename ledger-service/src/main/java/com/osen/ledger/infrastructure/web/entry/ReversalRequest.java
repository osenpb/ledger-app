package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.application.model.ReversalCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record ReversalRequest(
        @Size(min = 1, max = 60) String sourceSystem,
        @Size(min = 1, max = 120) String externalId,
        @NotBlank @Size(max = 255) String description,
        @NotNull Instant occurredAt) {

    public ReversalCommand toCommand() {
        return new ReversalCommand(sourceSystem, externalId, description, occurredAt);
    }
}
