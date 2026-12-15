package com.osen.reconciliation.application.port;

import com.osen.reconciliation.domain.bank.StatementFormat;
import reactor.core.publisher.Mono;

public interface StatementFormatRepository {
    Mono<StatementFormat> find(String accountCode);

    Mono<StatementFormat> upsert(String accountCode, StatementFormat format);

    Mono<Boolean> delete(String accountCode);
}
