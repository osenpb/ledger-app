package com.osen.ledger.infrastructure.persistence;

import com.osen.ledger.application.port.Outbox;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.journal.JournalEntry;
import com.osen.ledger.infrastructure.messaging.AccountCreatedMessage;
import com.osen.ledger.infrastructure.messaging.EntryPostedMessage;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OutboxAdapter implements Outbox {

    private final DatabaseClient db;
    private final JsonMapper json;

    public OutboxAdapter(DatabaseClient db, JsonMapper json) {
        this.db = db;
        this.json = json;
    }

    public record Pending(long id, boolean account, String key, String payload) {}

    @Override
    public Mono<Void> add(JournalEntry entry, Map<UUID, Account> accounts) {
        // Un asiento y su reversa comparten clave: van a la misma partición y se consumen en orden.
        UUID key = Objects.requireNonNullElse(entry.reversesEntryId(), entry.id());
        return Mono.fromSupplier(() -> json.writeValueAsString(EntryPostedMessage.from(entry, accounts)))
                .flatMap(payload -> db.sql(
                                "INSERT INTO outbox (entry_id, message_key, payload) VALUES (:entry, :key, :payload)")
                        .bind("entry", entry.id())
                        .bind("key", key.toString())
                        .bind("payload", payload)
                        .then());
    }

    @Override
    public Mono<Void> add(Account account) {
        return Mono.fromSupplier(() -> json.writeValueAsString(AccountCreatedMessage.from(account)))
                .flatMap(payload -> db.sql(
                                "INSERT INTO outbox (account_id, message_key, payload) VALUES (:account, :key, :payload)")
                        .bind("account", account.id())
                        .bind("key", account.id().toString())
                        .bind("payload", payload)
                        .then());
    }

    public Flux<Pending> pending(int limit) {
        return db.sql("SELECT id, account_id IS NOT NULL AS is_account, message_key, payload FROM outbox "
                        + "WHERE published_at IS NULL ORDER BY id LIMIT :limit")
                .bind("limit", limit)
                .map(row -> new Pending(
                        row.get("id", Long.class),
                        row.get("is_account", Boolean.class),
                        row.get("message_key", String.class),
                        row.get("payload", String.class)))
                .all();
    }

    public Mono<Void> markPublished(long id) {
        return db.sql("UPDATE outbox SET published_at = now() WHERE id = :id")
                .bind("id", id)
                .then();
    }
}
