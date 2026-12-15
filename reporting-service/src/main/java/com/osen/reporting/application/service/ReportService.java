package com.osen.reporting.application.service;

import com.osen.reporting.application.port.LedgerProjection;
import com.osen.reporting.domain.exception.InvalidRequestException;
import com.osen.reporting.domain.statement.BalanceSheet;
import com.osen.reporting.domain.statement.IncomeStatement;
import com.osen.reporting.domain.statement.Statements;
import java.time.Instant;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class ReportService {

    private final LedgerProjection ledger;

    public ReportService(LedgerProjection ledger) {
        this.ledger = ledger;
    }

    /** {@code asOf} defaults to now. Entries are dated by when they occurred, as in the ledger's trial balance. */
    public Mono<BalanceSheet> balanceSheet(Instant asOf) {
        Instant date = asOf == null ? Instant.now() : asOf;
        return ledger.balancesUpTo(date).collectList().map(balances -> Statements.balanceSheet(date, balances));
    }

    public Mono<IncomeStatement> incomeStatement(Instant from, Instant to) {
        return Mono.defer(() -> {
            if (!from.isBefore(to)) {
                throw new InvalidRequestException("'from' must be before 'to'");
            }
            return ledger.balancesBetween(from, to)
                    .collectList()
                    .map(balances -> Statements.incomeStatement(from, to, balances));
        });
    }

    public Mono<Instant> lastPostedAt() {
        return ledger.lastPostedAt();
    }
}
