package com.osen.ledger.domain;

import java.time.Instant;
import java.util.UUID;

public record ClosedPeriod(UUID id, Instant closedThrough, Instant closedAt, String note) {}
