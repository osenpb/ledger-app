package com.osen.ledger.domain.deadletter;

import java.time.Instant;
import java.util.UUID;

public record DeadLetter(
        UUID id,
        String originalTopic,
        String key,
        String payload,
        String error,
        Instant receivedAt,
        DeadLetterStatus status,
        int attempts,
        String lastError,
        Instant resolvedAt,
        String note) {

    public DeadLetter reprocessed(Instant at) {
        return new DeadLetter(
                id,
                originalTopic,
                key,
                payload,
                error,
                receivedAt,
                DeadLetterStatus.REPROCESSED,
                attempts + 1,
                null,
                at,
                note);
    }

    public DeadLetter failed(String reason) {
        return new DeadLetter(
                id, originalTopic, key, payload, error, receivedAt, status, attempts + 1, reason, resolvedAt, note);
    }

    public DeadLetter discarded(String reason, Instant at) {
        return new DeadLetter(
                id,
                originalTopic,
                key,
                payload,
                error,
                receivedAt,
                DeadLetterStatus.DISCARDED,
                attempts,
                lastError,
                at,
                reason);
    }
}
