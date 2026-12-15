package com.osen.ledger.application.port;

import com.osen.ledger.domain.journal.JournalEntry;

/** Avisa de un asiento nuevo, solo después de confirmada su transacción. */
public interface EntryEvents {
    void announce(JournalEntry entry);
}
