package com.osen.reconciliation.application.service;

import com.osen.reconciliation.application.model.FormatLookup;
import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.application.port.StatementFormatRepository;
import com.osen.reconciliation.domain.bank.StatementFormat;
import com.osen.reconciliation.domain.exception.InvalidEntryException;
import com.osen.reconciliation.domain.exception.NotFoundException;
import com.osen.reconciliation.domain.ledger.Account;
import com.osen.reconciliation.domain.ledger.AccountType;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/** El formato del extracto de cada cuenta banco. Sin uno guardado se usa el de por defecto. */
@Service
public class StatementFormatService {

    private final LedgerProjection ledger;
    private final StatementFormatRepository formats;

    public StatementFormatService(LedgerProjection ledger, StatementFormatRepository formats) {
        this.ledger = ledger;
        this.formats = formats;
    }

    public Mono<FormatLookup> get(String accountCode) {
        return bank(accountCode).flatMap(account -> formats.find(account.code())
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
            return bank(accountCode).flatMap(account -> formats.upsert(account.code(), format));
        });
    }

    /** Vuelve al formato por defecto. */
    public Mono<Boolean> reset(String accountCode) {
        return bank(accountCode).flatMap(account -> formats.delete(account.code()));
    }

    private Mono<Account> bank(String accountCode) {
        return ledger.findAccount(accountCode)
                .switchIfEmpty(Mono.error(() -> new NotFoundException("account " + accountCode)))
                .flatMap(account -> account.type() == AccountType.ASSET
                        ? Mono.just(account)
                        : Mono.error(new InvalidEntryException(
                                "account " + accountCode + " is not an ASSET account, so it cannot be a bank")));
    }
}
