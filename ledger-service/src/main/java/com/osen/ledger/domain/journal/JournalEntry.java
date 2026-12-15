package com.osen.ledger.domain.journal;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

public record JournalEntry(
        UUID id,
        String sourceSystem,
        String externalId,
        String description,
        Instant occurredAt,
        Instant postedAt,
        UUID reversesEntryId,
        List<PostedLine> lines,
        Map<String, String> metadata) {

    public boolean matches(NewEntry request) {
        return description.equals(request.description())
                && occurredAt.equals(request.occurredAt())
                && Objects.equals(reversesEntryId, request.reversesEntryId())
                && lines.size() == request.lines().size()
                && IntStream.range(0, lines.size())
                        .allMatch(i -> sameMovement(
                                lines.get(i).line(), request.lines().get(i)));
    }

    private static boolean sameMovement(Line own, Line other) {
        return own.accountId().equals(other.accountId())
                && own.side() == other.side()
                && own.amount().compareTo(other.amount()) == 0;
    }
}
