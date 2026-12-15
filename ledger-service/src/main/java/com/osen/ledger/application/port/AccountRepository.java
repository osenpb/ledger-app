package com.osen.ledger.application.port;

import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.NewAccount;
import com.osen.ledger.domain.period.BalanceMismatch;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface AccountRepository {
    /** Vacío si el código ya existe. */
    Mono<Account> insertIfAbsent(NewAccount account);

    Mono<Account> find(UUID id);

    Mono<Account> findByCode(String code);

    Flux<Account> list();

    Flux<Account> lock(Collection<UUID> ids);

    Mono<Void> updateBalance(UUID id, BigDecimal balance);

    Flux<BalanceMismatch> mismatches();
}
