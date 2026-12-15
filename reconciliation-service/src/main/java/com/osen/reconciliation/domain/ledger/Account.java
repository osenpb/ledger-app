package com.osen.reconciliation.domain.ledger;

/** Una cuenta del ledger, tal como la publicó. */
public record Account(String code, String name, AccountType type, String currency) {}
