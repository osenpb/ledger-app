package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.application.model.CoreItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CoreItemRequest(
        @NotBlank String externalId,
        @NotNull @jakarta.validation.constraints.Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull BigDecimal amount) {

    public CoreItem toDomain() {
        return new CoreItem(externalId, currency, amount);
    }
}
