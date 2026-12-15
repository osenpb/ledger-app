package com.osen.ledger.application.port;

import com.osen.ledger.domain.StatementFormat;
import java.util.UUID;
import reactor.core.publisher.Mono;

public interface StatementFormatRepository {
    Mono<StatementFormat> find(UUID accountId);

    Mono<StatementFormat> upsert(UUID accountId, StatementFormat format);

    Mono<Boolean> delete(UUID accountId);
}
