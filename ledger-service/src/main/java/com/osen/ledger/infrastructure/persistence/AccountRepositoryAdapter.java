package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.AccountRepository;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.NewAccount;
import com.osen.ledger.domain.period.BalanceMismatch;
import com.osen.ledger.infrastructure.persistence.entity.AccountEntity;
import com.osen.ledger.infrastructure.persistence.repository.AccountR2dbcRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class AccountRepositoryAdapter implements AccountRepository {

    private final AccountR2dbcRepository accounts;

    public AccountRepositoryAdapter(AccountR2dbcRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public Mono<Account> insertIfAbsent(NewAccount account) {
        return accounts.insertIfAbsent(
                        account.code(), account.name(), account.type(), account.currency(), account.allowsNegative())
                .map(AccountEntity::toDomain);
    }

    @Override
    public Mono<Account> find(UUID id) {
        return accounts.findById(id).map(AccountEntity::toDomain);
    }

    @Override
    public Mono<Account> findByCode(String code) {
        return accounts.findByCode(code).map(AccountEntity::toDomain);
    }

    @Override
    public Flux<Account> list() {
        return accounts.listAll().map(AccountEntity::toDomain);
    }

    @Override
    public Flux<Account> lock(Collection<UUID> ids) {
        return accounts.lock(ids).map(AccountEntity::toDomain);
    }

    @Override
    public Mono<Void> updateBalance(UUID id, BigDecimal balance) {
        return accounts.updateBalance(id, balance)
                .filter(rows -> rows == 1)
                .switchIfEmpty(Mono.error(() -> new IllegalStateException("account " + id + " was not updated")))
                .then();
    }

    @Override
    public Flux<BalanceMismatch> mismatches() {
        return accounts.mismatches();
    }
}
