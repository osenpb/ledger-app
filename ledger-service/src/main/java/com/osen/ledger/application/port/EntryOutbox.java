package com.osen.ledger.application.port;

import com.osen.ledger.domain.Account;
import com.osen.ledger.domain.JournalEntry;
import java.util.Map;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** Deja un asiento nuevo pendiente de publicar. Se llama dentro de la transacción que lo contabiliza. */
public interface EntryOutbox {
    Mono<Void> add(JournalEntry entry, Map<UUID, Account> accounts);
}
