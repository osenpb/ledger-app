-- El outbox lleva también las cuentas nuevas: cada fila es de un asiento o de una cuenta.
ALTER TABLE outbox
    ALTER COLUMN entry_id DROP NOT NULL,
    ADD COLUMN account_id UUID UNIQUE REFERENCES account (id),
    ADD CHECK (num_nonnulls(entry_id, account_id) = 1);

-- Las cuentas que ya existían también se publican.
INSERT INTO outbox (account_id, message_key, payload)
SELECT id,
       id::text,
       json_build_object('eventType', 'AccountCreated', 'schemaVersion', 1, 'code', code, 'name', name,
                         'type', type, 'currency', trim(currency))::text
FROM account;
