package com.osen.ledger.infrastructure.web.deadletter;

import com.osen.ledger.domain.deadletter.DeadLetter;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import java.time.Instant;
import java.util.UUID;

public record DeadLetterResponse(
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

    public static DeadLetterResponse from(DeadLetter letter) {
        return new DeadLetterResponse(
                letter.id(),
                letter.originalTopic(),
                letter.key(),
                letter.payload(),
                letter.error(),
                letter.receivedAt(),
                letter.status(),
                letter.attempts(),
                letter.lastError(),
                letter.resolvedAt(),
                letter.note());
    }
}
