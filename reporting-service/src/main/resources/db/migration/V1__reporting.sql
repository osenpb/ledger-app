-- Copy of what the ledger publishes, with only what the statements need. Nobody else writes it.
CREATE TABLE account (
    code     VARCHAR(80)  PRIMARY KEY,
    name     VARCHAR(160) NOT NULL,
    type     VARCHAR(16)  NOT NULL,
    currency CHAR(3)      NOT NULL
);

CREATE TABLE entry (
    id          UUID PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    posted_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX entry_occurred_idx ON entry (occurred_at);
CREATE INDEX entry_posted_idx ON entry (posted_at);

CREATE TABLE entry_line (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entry_id     UUID        NOT NULL REFERENCES entry (id),
    account_code VARCHAR(80) NOT NULL REFERENCES account (code),
    side         VARCHAR(6)  NOT NULL CHECK (side IN ('DEBIT', 'CREDIT')),
    amount       NUMERIC     NOT NULL CHECK (amount > 0)
);
CREATE INDEX entry_line_entry_idx ON entry_line (entry_id);
CREATE INDEX entry_line_account_idx ON entry_line (account_code);
