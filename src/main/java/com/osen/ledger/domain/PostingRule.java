package com.osen.ledger.domain;

public record PostingRule(String sourceSystem, String eventType, String debitAccount, String creditAccount) {}
