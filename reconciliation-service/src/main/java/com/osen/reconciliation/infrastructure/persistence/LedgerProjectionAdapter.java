package com.osen.reconciliation.infrastructure.persistence;

import com.osen.reconciliation.application.port.LedgerProjection;
import com.osen.reconciliation.domain.ledger.Account;
import com.osen.reconciliation.domain.ledger.AccountMovement;
import com.osen.reconciliation.domain.ledger.AccountType;
import com.osen.reconciliation.domain.ledger.LedgerEntry;
import com.osen.reconciliation.domain.ledger.LedgerTotal;
import io.r2dbc.postgresql.codec.Json;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

@Component
public class LedgerProjectionAdapter implements LedgerProjection {

    private final DatabaseClient db;
    private final TransactionalOperator transaction;
    private final JsonMapper json;

    public LedgerProjectionAdapter(DatabaseClient db, TransactionalOperator transaction, JsonMapper json) {
        this.db = db;
        this.transaction = transaction;
        this.json = json;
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
    public Mono<Void> saveEntry(LedgerEntry entry) {
        var insert = db.sql("INSERT INTO entry (id, source_system, external_id, occurred_at, posted_at, "
                        + "reverses_entry_id, metadata) VALUES (:id, :source, :external, :occurred, :posted, "
                        + ":reverses, :metadata) ON CONFLICT (id) DO NOTHING")
                .bind("id", entry.id())
                .bind("source", entry.sourceSystem())
                .bind("external", entry.externalId())
                .bind("occurred", entry.occurredAt())
                .bind("posted", entry.postedAt())
                .bind("metadata", Json.of(json.writeValueAsString(entry.metadata())));
        insert = entry.reversesEntryId() == null
                ? insert.bindNull("reverses", UUID.class)
                : insert.bind("reverses", entry.reversesEntryId());

        Mono<Void> lines = Flux.fromIterable(entry.lines())
                .concatMap(line -> saveAccount(line.account()).then(saveLine(entry.id(), line)))
                .then();
        return transaction.transactional(
                insert.fetch().rowsUpdated().flatMap(inserted -> inserted == 0 ? Mono.empty() : lines));
    }

    private Mono<Void> saveLine(UUID entryId, LedgerEntry.Line line) {
        return db.sql("INSERT INTO entry_line (entry_id, account_code, side, amount, currency) "
                        + "VALUES (:entry, :code, :side, :amount, :currency)")
                .bind("entry", entryId)
                .bind("code", line.account().code())
                .bind("side", line.side())
                .bind("amount", line.amount())
                .bind("currency", line.account().currency())
                .then();
    }

    @Override
    public Mono<Account> findAccount(String code) {
        return db.sql("SELECT code, name, type, currency FROM account WHERE code = :code")
                .bind("code", code)
                .map(row -> new Account(
                        row.get("code", String.class),
                        row.get("name", String.class),
                        AccountType.valueOf(row.get("type", String.class)),
                        row.get("currency", String.class)))
                .one();
    }

    @Override
    public Flux<LedgerTotal> totals(String sourceSystem, Instant from, Instant to, String eventType) {
        var query = db.sql(
                        """
                        SELECT COALESCE(o.metadata ->> 'adjusts', o.external_id, e.metadata ->> 'adjusts',
                                        e.external_id) AS external_id,
                               l.currency,
                               SUM(CASE WHEN e.reverses_entry_id IS NULL THEN l.amount ELSE -l.amount END) AS amount
                        FROM entry e
                        LEFT JOIN entry o ON o.id = e.reverses_entry_id
                        JOIN entry_line l ON l.entry_id = e.id AND l.side = 'DEBIT'
                        WHERE e.source_system = :sourceSystem
                          AND e.occurred_at >= :from AND e.occurred_at < :to
                          AND (CAST(:eventType AS VARCHAR) IS NULL
                               OR COALESCE(o.metadata, e.metadata) ->> 'factType' = :eventType
                               OR COALESCE(o.metadata, e.metadata) ->> 'eventType' = :eventType)
                        GROUP BY 1, l.currency
                        HAVING SUM(CASE WHEN e.reverses_entry_id IS NULL THEN l.amount ELSE -l.amount END) <> 0
                        ORDER BY 1
                        """)
                .bind("sourceSystem", sourceSystem)
                .bind("from", from)
                .bind("to", to);
        query = eventType == null ? query.bindNull("eventType", String.class) : query.bind("eventType", eventType);
        return query.map(row -> new LedgerTotal(
                        row.get("external_id", String.class),
                        row.get("currency", String.class),
                        row.get("amount", BigDecimal.class)))
                .all();
    }

    @Override
    public Flux<AccountMovement> movements(String accountCode, Instant from, Instant to) {
        return db.sql(
                        """
                        SELECT e.id, e.external_id, e.occurred_at,
                               CASE WHEN l.side = 'DEBIT' THEN l.amount ELSE -l.amount END AS amount
                        FROM entry_line l
                        JOIN entry e ON e.id = l.entry_id
                        WHERE l.account_code = :code AND e.occurred_at >= :from AND e.occurred_at < :to
                        ORDER BY e.occurred_at, l.id
                        """)
                .bind("code", accountCode)
                .bind("from", from)
                .bind("to", to)
                .map(row -> new AccountMovement(
                        row.get("id", UUID.class),
                        row.get("external_id", String.class),
                        row.get("occurred_at", OffsetDateTime.class).toInstant(),
                        row.get("amount", BigDecimal.class)))
                .all();
    }

    @Override
    public Mono<Instant> lastPostedAt() {
        return db.sql("SELECT posted_at FROM entry ORDER BY posted_at DESC LIMIT 1")
                .map(row -> row.get("posted_at", OffsetDateTime.class).toInstant())
                .one();
    }
}
