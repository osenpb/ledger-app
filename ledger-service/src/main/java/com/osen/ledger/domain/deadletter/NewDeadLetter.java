package com.osen.ledger.domain.deadletter;

public record NewDeadLetter(
        String originalTopic,
        String key,
        String payload,
        String error,
        String dltTopic,
        int dltPartition,
        long dltOffset) {}
