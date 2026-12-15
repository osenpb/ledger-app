-- Los montos dejan de fijarse a 2 decimales: cada moneda define su escala (PEN 2, JPY 0, BTC 8...) y el servicio la valida.
-- NUMERIC sin escala conserva la escala con que se guardó, así que los montos existentes siguen mostrándose igual.
ALTER TABLE account ALTER COLUMN balance TYPE NUMERIC;
ALTER TABLE journal_line ALTER COLUMN amount TYPE NUMERIC, ALTER COLUMN balance_after TYPE NUMERIC;
ALTER TABLE reconciliation_item ALTER COLUMN core_amount TYPE NUMERIC, ALTER COLUMN ledger_amount TYPE NUMERIC;
