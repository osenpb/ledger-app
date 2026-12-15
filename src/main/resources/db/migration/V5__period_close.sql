-- Cierre de períodos: no se aceptan asientos con occurred_at anterior a la fecha de cierre vigente. Solo se agrega.
CREATE TABLE period_close (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    closed_through TIMESTAMPTZ NOT NULL,
    closed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    note          VARCHAR(500)
);
CREATE UNIQUE INDEX period_close_through_idx ON period_close (closed_through);

CREATE TRIGGER period_close_append_only BEFORE UPDATE OR DELETE ON period_close
    FOR EACH ROW EXECUTE FUNCTION reject_journal_change();
