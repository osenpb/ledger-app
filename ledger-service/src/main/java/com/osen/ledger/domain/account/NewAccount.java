package com.osen.ledger.domain.account;

public record NewAccount(String code, String name, AccountType type, String currency, boolean allowsNegative) {}
