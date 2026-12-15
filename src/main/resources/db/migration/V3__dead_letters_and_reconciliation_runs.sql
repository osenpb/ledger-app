-- Mensajes que no se pudieron contabilizar y terminaron en un topic .dlt. Se guardan para verlos, reprocesarlos o descartarlos.
CREATE TABLE dead_letter (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_topic  VARCHAR(200) NOT NULL,
    message_key     VARCHAR(200),
    payload         TEXT         NOT NULL,
    error           TEXT,
    dlt_topic       VARCHAR(200) NOT NULL,
    dlt_partition   INT          NOT NULL,
    dlt_offset      BIGINT       NOT NULL,
    received_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    status          VARCHAR(12)  NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REPROCESSED', 'DISCARDED')),
    attempts        INT          NOT NULL DEFAULT 0,
    last_error      TEXT,
    resolved_at     TIMESTAMPTZ,
    note            VARCHAR(500),
    UNIQUE (dlt_topic, dlt_partition, dlt_offset)
);

-- Cada conciliación se guarda, con sus diferencias y lo que se decidió de cada una.
CREATE TABLE reconciliation_run (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_system VARCHAR(60) NOT NULL,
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
    core_amount   NUMERIC(19, 2),
    ledger_amount NUMERIC(19, 2),
    status        VARCHAR(10)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'IGNORED')),
    note          VARCHAR(500),
    resolved_at   TIMESTAMPTZ
);
CREATE INDEX reconciliation_item_run_idx ON reconciliation_item (run_id);
