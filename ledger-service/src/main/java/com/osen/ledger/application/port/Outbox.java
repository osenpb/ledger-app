package com.osen.ledger.application.port;

import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.journal.JournalEntry;
import java.util.Map;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** Deja un hecho pendiente de publicar. Se llama dentro de la transacción que lo registra. */
public interface Outbox {
    Mono<Void> add(JournalEntry entry, Map<UUID, Account> accounts);

    Mono<Void> add(Account account);
}
