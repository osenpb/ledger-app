-- Eventos por publicar en Kafka. Se escriben en la misma transacción que el asiento: no hay asiento sin evento.
CREATE TABLE outbox (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entry_id     UUID         NOT NULL UNIQUE REFERENCES journal_entry (id),
    message_key  VARCHAR(36)  NOT NULL,
    payload      TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ
);
CREATE INDEX outbox_pending_idx ON outbox (id) WHERE published_at IS NULL;
