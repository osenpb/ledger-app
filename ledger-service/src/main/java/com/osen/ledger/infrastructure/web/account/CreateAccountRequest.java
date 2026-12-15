package com.osen.ledger.infrastructure.web.account;

import com.osen.ledger.domain.account.AccountType;
import com.osen.ledger.domain.account.NewAccount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAccountRequest(
        @NotBlank @Size(max = 80) String code,
        @NotBlank @Size(max = 160) String name,
        @NotNull AccountType type,
        @NotNull @jakarta.validation.constraints.Pattern(regexp = "[A-Z]{3}") String currency,
        Boolean allowsNegative) {

    public NewAccount toDomain() {
        return new NewAccount(code, name, type, currency, Boolean.TRUE.equals(allowsNegative));
    }
}
