package com.osen.ledger.infrastructure.web.posting;

import com.osen.ledger.domain.posting.PostingRule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PostingRuleRequest(
        @NotBlank @Size(max = 60) String sourceSystem,
        @NotBlank @Size(max = 80) String eventType,
        @NotBlank @Size(max = 160) String debitAccount,
        @NotBlank @Size(max = 160) String creditAccount) {

    public PostingRule toDomain() {
        return new PostingRule(sourceSystem, eventType, debitAccount, creditAccount);
    }
}
