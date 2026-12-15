package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.domain.Currencies;
import com.osen.ledger.domain.account.Account;
import com.osen.ledger.domain.account.AccountType;
import java.util.UUID;

public record AccountResponse(
        UUID id, String code, String name, AccountType type, String currency, boolean allowsNegative, String balance) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.id(),
                account.code(),
                account.name(),
                account.type(),
                account.currency(),
                account.allowsNegative(),
                account.balance().setScale(Currencies.scale(account.currency())).toPlainString());
    }
}
