package com.osen.reconciliation.infrastructure.persistence;

import com.osen.reconciliation.application.port.StatementFormatRepository;
import com.osen.reconciliation.domain.bank.StatementFormat;
import com.osen.reconciliation.infrastructure.persistence.entity.StatementFormatEntity;
import com.osen.reconciliation.infrastructure.persistence.repository.StatementFormatR2dbcRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class StatementFormatRepositoryAdapter implements StatementFormatRepository {

    private final StatementFormatR2dbcRepository formats;

    public StatementFormatRepositoryAdapter(StatementFormatR2dbcRepository formats) {
        this.formats = formats;
    }

    @Override
    public Mono<StatementFormat> find(String accountCode) {
        return formats.findById(accountCode).map(StatementFormatEntity::toDomain);
    }

    @Override
    public Mono<StatementFormat> upsert(String accountCode, StatementFormat format) {
        return formats.upsert(
                        accountCode,
                        String.valueOf(format.delimiter()),
                        format.dateColumn(),
                        format.referenceColumn(),
                        format.amountColumn(),
                        format.creditColumn(),
                        format.debitColumn(),
                        format.dateFormat(),
                        String.valueOf(format.decimalSeparator()),
                        format.skipRows())
                .map(StatementFormatEntity::toDomain);
    }

    @Override
    public Mono<Boolean> delete(String accountCode) {
        return formats.existsById(accountCode)
                .flatMap(existed -> existed ? formats.deleteById(accountCode).thenReturn(true) : Mono.just(false));
    }
}
