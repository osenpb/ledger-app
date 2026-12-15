package com.osen.ledger.application.service;

import com.osen.ledger.application.port.PostingRuleRepository;
import com.osen.ledger.domain.exception.NotFoundException;
import com.osen.ledger.domain.posting.PostingRule;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class PostingRuleService {

    private final PostingRuleRepository rules;

    public PostingRuleService(PostingRuleRepository rules) {
        this.rules = rules;
    }

    public Flux<PostingRule> list() {
        return rules.list();
    }

    public Mono<PostingRule> save(PostingRule rule) {
        return rules.upsert(rule);
    }

    public Mono<Void> delete(String sourceSystem, String eventType) {
        return rules.delete(sourceSystem, eventType)
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(() -> new NotFoundException("rule " + sourceSystem + "/" + eventType)))
                .then();
    }
}
