package com.osen.reporting.infrastructure.persistence;

import com.osen.reporting.application.port.LedgerProjection;
import com.osen.reporting.domain.account.Account;
import com.osen.reporting.domain.account.AccountBalance;
import com.osen.reporting.domain.account.AccountType;
import com.osen.reporting.domain.entry.PostedEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class LedgerProjectionAdapter implements LedgerProjection {

    private static final String BALANCES_SELECT =
            """
            SELECT a.code, a.name, a.type, a.currency,
                   COALESCE(SUM(l.amount) FILTER (WHERE l.side = 'DEBIT'), 0) AS debit,
                   COALESCE(SUM(l.amount) FILTER (WHERE l.side = 'CREDIT'), 0) AS credit
            FROM entry_line l
            JOIN entry e ON e.id = l.entry_id
            JOIN account a ON a.code = l.account_code
            """;

    private static final String BALANCES_GROUP =
            """
            GROUP BY a.code, a.name, a.type, a.currency
            ORDER BY a.code
            """;

    private final DatabaseClient db;
    private final TransactionalOperator transaction;

    public LedgerProjectionAdapter(DatabaseClient db, TransactionalOperator transaction) {
        this.db = db;
        this.transaction = transaction;
    }

    @Override
    public Mono<Void> saveAccount(Account account) {
        return db.sql("INSERT INTO account (code, name, type, currency) VALUES (:code, :name, :type, :currency) "
                        + "ON CONFLICT (code) DO NOTHING")
                .bind("code", account.code())
                .bind("name", account.name())
                .bind("type", account.type().name())
                .bind("currency", account.currency())
                .then();
    }

    @Override
    public Mono<Void> saveEntry(PostedEntry entry) {
        var insert = db.sql("INSERT INTO entry (id, occurred_at, posted_at) VALUES (:id, :occurred, :posted) "
                        + "ON CONFLICT (id) DO NOTHING")
                .bind("id", entry.id())
                .bind("occurred", entry.occurredAt())
                .bind("posted", entry.postedAt());
        Mono<Void> lines = Flux.fromIterable(entry.lines())
                .concatMap(line -> saveAccount(line.account()).then(saveLine(entry, line)))
                .then();
        return transaction.transactional(
                insert.fetch().rowsUpdated().flatMap(inserted -> inserted == 0 ? Mono.empty() : lines));
    }

    private Mono<Void> saveLine(PostedEntry entry, PostedEntry.Line line) {
        return db.sql("INSERT INTO entry_line (entry_id, account_code, side, amount) "
                        + "VALUES (:entry, :code, :side, :amount)")
                .bind("entry", entry.id())
                .bind("code", line.account().code())
                .bind("side", line.side())
                .bind("amount", line.amount())
                .then();
    }

    @Override
    public Flux<AccountBalance> balancesUpTo(Instant asOf) {
        return balances(db.sql(BALANCES_SELECT + "WHERE e.occurred_at <= :to\n" + BALANCES_GROUP)
                .bind("to", asOf));
    }

    @Override
    public Flux<AccountBalance> balancesBetween(Instant from, Instant to) {
        return balances(
                db.sql(BALANCES_SELECT + "WHERE e.occurred_at >= :from AND e.occurred_at < :to\n" + BALANCES_GROUP)
                        .bind("from", from)
                        .bind("to", to));
    }

    private Flux<AccountBalance> balances(DatabaseClient.GenericExecuteSpec query) {
        return query.map(row -> new AccountBalance(
                        new Account(
                                row.get("code", String.class),
                                row.get("name", String.class),
                                AccountType.valueOf(row.get("type", String.class)),
                                row.get("currency", String.class)),
                        row.get("debit", BigDecimal.class),
                        row.get("credit", BigDecimal.class)))
                .all();
    }

    @Override
    public Mono<Instant> lastPostedAt() {
        return db.sql("SELECT posted_at FROM entry ORDER BY posted_at DESC LIMIT 1")
                .map(row -> row.get("posted_at", OffsetDateTime.class).toInstant())
                .one();
    }
}
