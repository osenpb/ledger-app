package com.osen.reconciliation.application.port;

import com.osen.reconciliation.domain.Account;
import com.osen.reconciliation.domain.AccountMovement;
import com.osen.reconciliation.domain.LedgerEntry;
import com.osen.reconciliation.domain.LedgerTotal;
import java.time.Instant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Lo que este servicio sabe del ledger. Va detrás de él mientras haya eventos sin consumir. */
public interface LedgerProjection {
    Mono<Void> saveAccount(Account account);

    /** Ignora un asiento ya guardado: los mensajes pueden llegar repetidos. */
    Mono<Void> saveEntry(LedgerEntry entry);

    Mono<Account> findAccount(String code);

    Flux<LedgerTotal> totals(String sourceSystem, Instant from, Instant to, String eventType);

    Flux<AccountMovement> movements(String accountCode, Instant from, Instant to);

    Mono<Instant> lastPostedAt();
}
