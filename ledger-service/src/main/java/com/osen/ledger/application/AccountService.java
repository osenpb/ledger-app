package com.osen.ledger.application;

import com.osen.ledger.application.port.AccountRepository;
import com.osen.ledger.application.port.JournalRepository;
import com.osen.ledger.domain.Account;
import com.osen.ledger.domain.BalanceMismatch;
import com.osen.ledger.domain.ConflictException;
import com.osen.ledger.domain.NewAccount;
import com.osen.ledger.domain.NotFoundException;
import com.osen.ledger.domain.StatementLine;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class AccountService {

    private final AccountRepository accounts;
    private final JournalRepository journal;

    public AccountService(AccountRepository accounts, JournalRepository journal) {
        this.accounts = accounts;
        this.journal = journal;
    }

    public Mono<Account> create(NewAccount account) {
        return accounts.insertIfAbsent(account)
                .switchIfEmpty(
                        Mono.error(() -> new ConflictException("account code " + account.code() + " already exists")));
    }

    public Mono<Account> ensure(NewAccount account) {
        return accounts.insertIfAbsent(account)
                .switchIfEmpty(Mono.defer(() -> accounts.findByCode(account.code())))
                .switchIfEmpty(
                        Mono.error(() -> new IllegalStateException("account " + account.code() + " disappeared")));
    }

    public Flux<Account> list() {
        return accounts.list();
    }

    public Mono<Account> get(UUID id) {
        return accounts.find(id).switchIfEmpty(Mono.error(() -> new NotFoundException("account " + id)));
    }

    public Flux<StatementLine> statement(UUID accountId, long after, int limit) {
        return get(accountId).thenMany(Flux.defer(() -> journal.statement(accountId, after, limit)));
    }

    public Flux<BalanceMismatch> mismatches() {
        return accounts.mismatches();
    }
}
