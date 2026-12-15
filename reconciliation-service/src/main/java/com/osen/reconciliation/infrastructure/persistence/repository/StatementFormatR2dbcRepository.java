package com.osen.reconciliation.infrastructure.persistence.repository;

import com.osen.reconciliation.infrastructure.persistence.entity.StatementFormatEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface StatementFormatR2dbcRepository extends ReactiveCrudRepository<StatementFormatEntity, String> {

    @Query(
            """
            INSERT INTO statement_format (account_code, delimiter, date_column, reference_column, amount_column, credit_column,
                                          debit_column, date_format, decimal_separator, skip_rows)
            VALUES (:accountCode, :delimiter, :dateColumn, :referenceColumn, :amountColumn, :creditColumn,
                    :debitColumn, :dateFormat, :decimalSeparator, :skipRows)
            ON CONFLICT (account_code) DO UPDATE SET
                delimiter = EXCLUDED.delimiter, date_column = EXCLUDED.date_column, reference_column = EXCLUDED.reference_column,
                amount_column = EXCLUDED.amount_column, credit_column = EXCLUDED.credit_column, debit_column = EXCLUDED.debit_column,
                date_format = EXCLUDED.date_format, decimal_separator = EXCLUDED.decimal_separator, skip_rows = EXCLUDED.skip_rows,
                updated_at = now()
            RETURNING account_code, delimiter, date_column, reference_column, amount_column, credit_column, debit_column,
                      date_format, decimal_separator, skip_rows
            """)
    Mono<StatementFormatEntity> upsert(
            String accountCode,
            String delimiter,
            String dateColumn,
            String referenceColumn,
            String amountColumn,
            String creditColumn,
            String debitColumn,
            String dateFormat,
            String decimalSeparator,
            int skipRows);
}
