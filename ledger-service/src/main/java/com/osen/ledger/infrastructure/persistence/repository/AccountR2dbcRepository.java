package com.osen.ledger.infrastructure.persistence.repository;

import com.osen.ledger.domain.account.AccountType;
import com.osen.ledger.domain.period.BalanceMismatch;
import com.osen.ledger.infrastructure.persistence.entity.AccountEntity;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface AccountR2dbcRepository extends ReactiveCrudRepository<AccountEntity, UUID> {

    @Query(
            """
            INSERT INTO account (code, name, type, currency, allows_negative)
            VALUES (:code, :name, :type, :currency, :allowsNegative)
            ON CONFLICT (code) DO NOTHING
            RETURNING *
            """)
    Mono<AccountEntity> insertIfAbsent(
            String code, String name, AccountType type, String currency, boolean allowsNegative);

    Mono<AccountEntity> findByCode(String code);

    @Query("SELECT * FROM account ORDER BY code")
    Flux<AccountEntity> listAll();

    @Query("SELECT * FROM account WHERE id IN (:ids) ORDER BY id FOR NO KEY UPDATE")
    Flux<AccountEntity> lock(Collection<UUID> ids);

    @Modifying
    @Query("UPDATE account SET balance = :balance WHERE id = :id")
    Mono<Integer> updateBalance(UUID id, BigDecimal balance);

    @Query(
            """
            SELECT a.id AS account_id, a.balance AS stored,
                   COALESCE(SUM(CASE
                       WHEN (l.side = 'DEBIT') = (a.type IN ('ASSET', 'EXPENSE')) THEN l.amount
                       ELSE -l.amount END), 0) AS computed
            FROM account a
            LEFT JOIN journal_line l ON l.account_id = a.id
            GROUP BY a.id, a.balance
            HAVING a.balance <> COALESCE(SUM(CASE
                       WHEN (l.side = 'DEBIT') = (a.type IN ('ASSET', 'EXPENSE')) THEN l.amount
                       ELSE -l.amount END), 0)
            """)
    Flux<BalanceMismatch> mismatches();
}
