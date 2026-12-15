package com.osen.ledger.application.service;

import com.osen.ledger.application.port.AccountRepository;
import com.osen.ledger.application.port.JournalRepository;
import com.osen.ledger.application.port.Outbox;
import com.osen.ledger.application.port.TransactionBoundary;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.NewAccount;
import com.osen.ledger.domain.exception.ConflictException;
import com.osen.ledger.domain.exception.NotFoundException;
import com.osen.ledger.domain.period.BalanceMismatch;
import com.osen.ledger.domain.period.StatementLine;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class AccountService {

    private final AccountRepository accounts;
    private final JournalRepository journal;

    private final Outbox outbox;
    private final TransactionBoundary transaction;

    public AccountService(
            AccountRepository accounts, JournalRepository journal, Outbox outbox, TransactionBoundary transaction) {
        this.accounts = accounts;
        this.journal = journal;
        this.outbox = outbox;
        this.transaction = transaction;
    }

    public Mono<Account> create(NewAccount account) {
        return insert(account)
                .switchIfEmpty(
                        Mono.error(() -> new ConflictException("account code " + account.code() + " already exists")));
    }

    public Mono<Account> ensure(NewAccount account) {
        return insert(account)
                .switchIfEmpty(Mono.defer(() -> accounts.findByCode(account.code())))
                .switchIfEmpty(
                        Mono.error(() -> new IllegalStateException("account " + account.code() + " disappeared")));
    }

    // Vacío si el código ya existe.
    private Mono<Account> insert(NewAccount account) {
        return transaction.run(() -> accounts.insertIfAbsent(account)
                .flatMap(saved -> outbox.add(saved).thenReturn(saved)));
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
