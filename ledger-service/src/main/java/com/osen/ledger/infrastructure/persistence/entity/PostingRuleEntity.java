package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.posting.PostingRule;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("posting_rule")
public record PostingRuleEntity(
        @Id UUID id,
        String sourceSystem,
        String eventType,
        String debitAccount,
        String creditAccount,
        Instant updatedAt) {

    public PostingRule toDomain() {
        return new PostingRule(sourceSystem, eventType, debitAccount, creditAccount);
    }
}
