package com.osen.ledger.domain.posting;

public record PostingRule(String sourceSystem, String eventType, String debitAccount, String creditAccount) {}
