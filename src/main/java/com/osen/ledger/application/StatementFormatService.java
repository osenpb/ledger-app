package com.osen.ledger.application;

import com.osen.ledger.application.port.AccountRepository;
import com.osen.ledger.application.port.StatementFormatRepository;
import com.osen.ledger.domain.Account;
import com.osen.ledger.domain.AccountType;
import com.osen.ledger.domain.InvalidEntryException;
import com.osen.ledger.domain.NotFoundException;
import com.osen.ledger.domain.StatementFormat;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/** El formato del extracto de cada cuenta banco. Sin uno guardado se usa el de por defecto. */
@Service
public class StatementFormatService {

    private final AccountRepository accounts;
    private final StatementFormatRepository formats;

    public StatementFormatService(AccountRepository accounts, StatementFormatRepository formats) {
        this.accounts = accounts;
        this.formats = formats;
    }

    public Mono<FormatLookup> get(String accountCode) {
        return bank(accountCode).flatMap(account -> formats.find(account.id())
                .map(format -> new FormatLookup(format, true))
                .defaultIfEmpty(new FormatLookup(StatementFormat.defaults(), false)));
    }

    public Mono<StatementFormat> save(String accountCode, StatementFormat format) {
        return Mono.defer(() -> {
            try {
                DateTimeFormatter.ofPattern(format.dateFormat());
            } catch (IllegalArgumentException invalid) {
                return Mono.error(new InvalidEntryException("invalid dateFormat '" + format.dateFormat() + "'"));
            }
            return bank(accountCode).flatMap(account -> formats.upsert(account.id(), format));
        });
    }

    /** Vuelve al formato por defecto. */
    public Mono<Boolean> reset(String accountCode) {
        return bank(accountCode).flatMap(account -> formats.delete(account.id()));
    }

    private Mono<Account> bank(String accountCode) {
        return accounts.findByCode(accountCode)
                .switchIfEmpty(Mono.error(() -> new NotFoundException("account " + accountCode)))
                .flatMap(account -> account.type() == AccountType.ASSET
                        ? Mono.just(account)
                        : Mono.error(new InvalidEntryException(
                                "account " + accountCode + " is not an ASSET account, so it cannot be a bank")));
    }
}
