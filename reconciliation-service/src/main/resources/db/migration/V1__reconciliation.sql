-- Copia de lo que publica el ledger, solo con lo que hace falta para conciliar. Nadie más la escribe.
CREATE TABLE account (
    code     VARCHAR(80)  PRIMARY KEY,
    name     VARCHAR(160) NOT NULL,
    type     VARCHAR(16)  NOT NULL,
    currency CHAR(3)      NOT NULL
);

CREATE TABLE entry (
    id                UUID PRIMARY KEY,
    source_system     VARCHAR(60)  NOT NULL,
    external_id       VARCHAR(120) NOT NULL,
    occurred_at       TIMESTAMPTZ  NOT NULL,
    posted_at         TIMESTAMPTZ  NOT NULL,
    reverses_entry_id UUID,
    metadata          JSONB        NOT NULL
);
CREATE INDEX entry_source_idx ON entry (source_system, occurred_at);

CREATE TABLE entry_line (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entry_id     UUID        NOT NULL REFERENCES entry (id),
    account_code VARCHAR(80) NOT NULL,
    side         VARCHAR(6)  NOT NULL CHECK (side IN ('DEBIT', 'CREDIT')),
    amount       NUMERIC     NOT NULL,
    currency     CHAR(3)     NOT NULL
);
CREATE INDEX entry_line_entry_idx ON entry_line (entry_id);
CREATE INDEX entry_line_account_idx ON entry_line (account_code);

CREATE TABLE reconciliation_run (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    run_kind      VARCHAR(10) NOT NULL CHECK (run_kind IN ('SOURCE', 'BANK')),
    source_system VARCHAR(80) NOT NULL,
    period_from   TIMESTAMPTZ NOT NULL,
    period_to     TIMESTAMPTZ NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    matched       INT         NOT NULL,
    core_items    INT         NOT NULL
);

CREATE TABLE reconciliation_item (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    run_id        UUID         NOT NULL REFERENCES reconciliation_run (id),
    kind          VARCHAR(12)  NOT NULL CHECK (kind IN ('MISSING', 'UNEXPECTED', 'MISMATCH')),
    external_id   VARCHAR(120) NOT NULL,
    currency      CHAR(3)      NOT NULL,
    core_amount   NUMERIC,
    ledger_amount NUMERIC,
    status        VARCHAR(10)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'IGNORED')),
    note          VARCHAR(500),
    resolved_at   TIMESTAMPTZ
);
CREATE INDEX reconciliation_item_run_idx ON reconciliation_item (run_id);

CREATE TABLE statement_format (
    account_code      VARCHAR(80)  PRIMARY KEY,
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
