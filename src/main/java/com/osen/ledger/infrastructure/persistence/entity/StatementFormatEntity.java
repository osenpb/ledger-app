package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.StatementFormat;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("statement_format")
public record StatementFormatEntity(
        @Id UUID accountId,
        String delimiter,
        String dateColumn,
        String referenceColumn,
        String amountColumn,
        String creditColumn,
        String debitColumn,
        String dateFormat,
        String decimalSeparator,
        int skipRows) {

    public StatementFormat toDomain() {
        return new StatementFormat(
                delimiter.charAt(0),
                dateColumn,
                referenceColumn,
                amountColumn,
                creditColumn,
                debitColumn,
                dateFormat,
                decimalSeparator.charAt(0),
                skipRows);
    }
}
