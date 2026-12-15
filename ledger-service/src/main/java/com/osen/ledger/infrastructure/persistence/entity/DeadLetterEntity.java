package com.osen.ledger.infrastructure.persistence.entity;

import com.osen.ledger.domain.deadletter.DeadLetter;
import com.osen.ledger.domain.deadletter.DeadLetterStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("dead_letter")
public record DeadLetterEntity(
        @Id UUID id,
        String originalTopic,
        String messageKey,
        String payload,
        String error,
        String dltTopic,
        int dltPartition,
        long dltOffset,
        Instant receivedAt,
        DeadLetterStatus status,
        int attempts,
        String lastError,
        Instant resolvedAt,
        String note) {

    public DeadLetter toDomain() {
        return new DeadLetter(
                id,
                originalTopic,
                messageKey,
                payload,
                error,
                receivedAt,
                status,
                attempts,
                lastError,
                resolvedAt,
                note);
    }

    public static DeadLetterEntity from(DeadLetter letter, DeadLetterEntity previous) {
        return new DeadLetterEntity(
                previous.id,
                previous.originalTopic,
                previous.messageKey,
                previous.payload,
                previous.error,
                previous.dltTopic,
                previous.dltPartition,
                previous.dltOffset,
                previous.receivedAt,
                letter.status(),
                letter.attempts(),
                letter.lastError(),
                letter.resolvedAt(),
                letter.note());
    }
}
