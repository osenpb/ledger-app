package com.osen.reporting.application.port;

import com.osen.reporting.domain.account.Account;
import com.osen.reporting.domain.account.AccountBalance;
import com.osen.reporting.domain.entry.PostedEntry;
import java.time.Instant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** What this service knows about the ledger. It lags behind it while there are unconsumed events. */
public interface LedgerProjection {

    Mono<Void> saveAccount(Account account);

    /** Ignores an entry that is already stored: messages can arrive more than once. */
    Mono<Void> saveEntry(PostedEntry entry);

    /** Debits and credits per account over every entry that occurred at or before {@code asOf}. */
    Flux<AccountBalance> balancesUpTo(Instant asOf);

    /** Debits and credits per account over the entries that occurred in [from, to). */
    Flux<AccountBalance> balancesBetween(Instant from, Instant to);

    Mono<Instant> lastPostedAt();
}
