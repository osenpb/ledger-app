package com.osen.ledger.application.port;

import com.osen.ledger.domain.posting.PostingRule;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PostingRuleRepository {
    Mono<PostingRule> find(String sourceSystem, String eventType);

    Flux<PostingRule> list();

    Mono<PostingRule> upsert(PostingRule rule);

    Mono<Boolean> delete(String sourceSystem, String eventType);
}
