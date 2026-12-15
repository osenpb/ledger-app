package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.StatementFormatRepository;
import com.osen.ledger.domain.StatementFormat;
import com.osen.ledger.infrastructure.persistence.entity.StatementFormatEntity;
import com.osen.ledger.infrastructure.persistence.repository.StatementFormatR2dbcRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class StatementFormatRepositoryAdapter implements StatementFormatRepository {

    private final StatementFormatR2dbcRepository formats;

    public StatementFormatRepositoryAdapter(StatementFormatR2dbcRepository formats) {
        this.formats = formats;
    }

    @Override
    public Mono<StatementFormat> find(UUID accountId) {
        return formats.findById(accountId).map(StatementFormatEntity::toDomain);
    }

    @Override
    public Mono<StatementFormat> upsert(UUID accountId, StatementFormat format) {
        return formats.upsert(
                        accountId,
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
    public Mono<Boolean> delete(UUID accountId) {
        return formats.existsById(accountId)
                .flatMap(existed -> existed ? formats.deleteById(accountId).thenReturn(true) : Mono.just(false));
    }
}
