package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.PostingRuleRepository;
import com.osen.ledger.domain.posting.PostingRule;
import com.osen.ledger.infrastructure.persistence.entity.PostingRuleEntity;
import com.osen.ledger.infrastructure.persistence.repository.PostingRuleR2dbcRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class PostingRuleRepositoryAdapter implements PostingRuleRepository {

    private final PostingRuleR2dbcRepository rules;

    public PostingRuleRepositoryAdapter(PostingRuleR2dbcRepository rules) {
        this.rules = rules;
    }

    @Override
    public Mono<PostingRule> find(String sourceSystem, String eventType) {
        return rules.findBySourceSystemAndEventType(sourceSystem, eventType).map(PostingRuleEntity::toDomain);
    }

    @Override
    public Flux<PostingRule> list() {
        return rules.listAll().map(PostingRuleEntity::toDomain);
    }

    @Override
    public Mono<PostingRule> upsert(PostingRule rule) {
        return rules.upsert(rule.sourceSystem(), rule.eventType(), rule.debitAccount(), rule.creditAccount())
                .map(PostingRuleEntity::toDomain);
    }

    @Override
    public Mono<Boolean> delete(String sourceSystem, String eventType) {
        return rules.deleteRule(sourceSystem, eventType).map(rows -> rows > 0);
    }
}
