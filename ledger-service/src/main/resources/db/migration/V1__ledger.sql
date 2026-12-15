CREATE TABLE account (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(80)    NOT NULL UNIQUE,
    name            VARCHAR(160)   NOT NULL,
    type            VARCHAR(16)    NOT NULL CHECK (type IN ('ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE')),
    currency        CHAR(3)        NOT NULL,
    allows_negative BOOLEAN        NOT NULL DEFAULT FALSE,
    balance         NUMERIC(19, 2) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CHECK (allows_negative OR balance >= 0)
);

CREATE TABLE journal_entry (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_system     VARCHAR(60)  NOT NULL,
    external_id       VARCHAR(120) NOT NULL,
    description       VARCHAR(255) NOT NULL,
    occurred_at       TIMESTAMPTZ  NOT NULL,
    posted_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    reverses_entry_id UUID REFERENCES journal_entry (id),
    UNIQUE (source_system, external_id),
    UNIQUE (reverses_entry_id)
);

CREATE TABLE journal_line (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entry_id      UUID           NOT NULL REFERENCES journal_entry (id),
    account_id    UUID           NOT NULL REFERENCES account (id),
    side          VARCHAR(6)     NOT NULL CHECK (side IN ('DEBIT', 'CREDIT')),
    amount        NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    balance_after NUMERIC(19, 2) NOT NULL
);

CREATE INDEX journal_line_entry_idx ON journal_line (entry_id);
CREATE INDEX journal_line_account_idx ON journal_line (account_id, id);

CREATE FUNCTION reject_journal_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'journal is append-only' USING ERRCODE = 'restrict_violation';
END $$;

CREATE TRIGGER journal_entry_append_only BEFORE UPDATE OR DELETE ON journal_entry
    FOR EACH ROW EXECUTE FUNCTION reject_journal_change();
CREATE TRIGGER journal_line_append_only BEFORE UPDATE OR DELETE ON journal_line
    FOR EACH ROW EXECUTE FUNCTION reject_journal_change();

CREATE FUNCTION check_entry_balanced() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT 1
               FROM journal_line l
                        JOIN account a ON a.id = l.account_id
               WHERE l.entry_id = NEW.entry_id
               GROUP BY a.currency
               HAVING SUM(CASE WHEN l.side = 'DEBIT' THEN l.amount ELSE -l.amount END) <> 0) THEN
        RAISE EXCEPTION 'unbalanced journal entry %', NEW.entry_id USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END $$;

CREATE CONSTRAINT TRIGGER journal_line_balanced AFTER INSERT ON journal_line
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION check_entry_balanced();
