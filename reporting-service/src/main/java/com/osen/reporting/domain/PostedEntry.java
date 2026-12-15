package com.osen.reporting.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PostedEntry(UUID id, Instant occurredAt, Instant postedAt, List<Line> lines) {

    public record Line(Account account, String side, BigDecimal amount) {}
}
