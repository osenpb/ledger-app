-- Metadatos del asiento: JSON como texto (referencias del sistema de origen, centro de costo, etc.).
ALTER TABLE journal_entry ADD COLUMN metadata TEXT;
ALTER TABLE journal_entry ADD CONSTRAINT journal_entry_metadata_json CHECK (metadata IS NULL OR metadata::jsonb IS NOT NULL);

-- Reglas de contabilización: qué asiento genera cada tipo de evento de cada sistema de negocio.
-- Las cuentas pueden llevar {currency} o {atributo} del evento (p. ej. payable:participant:{participantId}:{currency}).
CREATE TABLE posting_rule (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_system  VARCHAR(60)  NOT NULL,
    event_type     VARCHAR(80)  NOT NULL,
    debit_account  VARCHAR(160) NOT NULL,
    credit_account VARCHAR(160) NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (source_system, event_type)
);
