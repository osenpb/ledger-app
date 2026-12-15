package com.osen.reconciliation.infrastructure.web.reconciliation;

import com.osen.reconciliation.domain.bank.StatementFormat;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Objects;

public record StatementFormatRequest(
        @NotNull @Size(min = 1, max = 1) String delimiter,
        @NotBlank @Size(max = 80) String dateColumn,
        @Size(max = 80) String referenceColumn,
        @Size(max = 80) String amountColumn,
        @Size(max = 80) String creditColumn,
        @Size(max = 80) String debitColumn,
        @NotBlank @Size(max = 40) String dateFormat,
        @NotNull @jakarta.validation.constraints.Pattern(regexp = "[.,]") String decimalSeparator,
        @PositiveOrZero Integer skipRows) {

    public StatementFormat toDomain() {
        try {
            return new StatementFormat(
                    delimiter.charAt(0),
                    dateColumn.strip(),
                    blankToNull(referenceColumn),
                    blankToNull(amountColumn),
                    blankToNull(creditColumn),
                    blankToNull(debitColumn),
                    dateFormat.strip(),
                    decimalSeparator.charAt(0),
                    Objects.requireNonNullElse(skipRows, 0));
        } catch (IllegalArgumentException invalid) {
            throw new InvalidEntryException(invalid.getMessage());
        }
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
