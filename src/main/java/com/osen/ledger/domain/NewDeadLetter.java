package com.osen.ledger.domain;

public record NewDeadLetter(
        String originalTopic,
        String key,
        String payload,
        String error,
        String dltTopic,
        int dltPartition,
        long dltOffset) {}
