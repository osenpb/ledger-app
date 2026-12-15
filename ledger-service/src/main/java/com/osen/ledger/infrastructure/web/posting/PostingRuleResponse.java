package com.osen.ledger.infrastructure.web.posting;

import com.osen.ledger.domain.posting.PostingRule;

public record PostingRuleResponse(String sourceSystem, String eventType, String debitAccount, String creditAccount) {

    public static PostingRuleResponse from(PostingRule rule) {
        return new PostingRuleResponse(
                rule.sourceSystem(), rule.eventType(), rule.debitAccount(), rule.creditAccount());
    }
}
