package com.osen.ledger.infrastructure.messaging;

import com.osen.ledger.domain.account.Account;

/** Mensaje de {@code ledger.accounts.v1}. El ejemplo del contrato está en {@code contracts/account-created.json}. */
public record AccountCreatedMessage(
        String eventType, int schemaVersion, String code, String name, String type, String currency) {

    public static AccountCreatedMessage from(Account account) {
        return new AccountCreatedMessage(
                "AccountCreated",
                1,
                account.code(),
                account.name(),
                account.type().name(),
                account.currency());
    }
}
