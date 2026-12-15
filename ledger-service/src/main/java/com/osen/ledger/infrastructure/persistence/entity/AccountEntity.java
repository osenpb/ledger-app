package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.AccountType;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("account")
public record AccountEntity(
        @Id UUID id,
        String code,
        String name,
        AccountType type,
        String currency,
        boolean allowsNegative,
        BigDecimal balance) {

    public Account toDomain() {
        return new Account(id, code, name, type, currency, allowsNegative, balance);
    }
}
