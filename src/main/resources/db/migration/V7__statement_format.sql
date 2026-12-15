-- Cómo leer el extracto CSV de cada cuenta banco. Sin fila, se usa el formato por defecto (date,reference,amount).
CREATE TABLE statement_format (
    account_id        UUID PRIMARY KEY REFERENCES account (id),
    delimiter         VARCHAR(1)   NOT NULL,
    date_column       VARCHAR(80)  NOT NULL,
    reference_column  VARCHAR(80),
    amount_column     VARCHAR(80),
    credit_column     VARCHAR(80),
    debit_column      VARCHAR(80),
    date_format       VARCHAR(40)  NOT NULL,
    decimal_separator VARCHAR(1)   NOT NULL CHECK (decimal_separator IN ('.', ',')),
    skip_rows         INT          NOT NULL CHECK (skip_rows >= 0),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (amount_column IS NOT NULL OR (credit_column IS NOT NULL AND debit_column IS NOT NULL))
);
