-- Una corrida concilia contra un sistema de origen (SOURCE) o contra el extracto de un banco (BANK).
-- En las corridas BANK, source_system guarda el código de la cuenta banco y los montos son con signo (+ entra, - sale).
ALTER TABLE reconciliation_run
    ADD COLUMN run_kind VARCHAR(10) NOT NULL DEFAULT 'SOURCE' CHECK (run_kind IN ('SOURCE', 'BANK'));
