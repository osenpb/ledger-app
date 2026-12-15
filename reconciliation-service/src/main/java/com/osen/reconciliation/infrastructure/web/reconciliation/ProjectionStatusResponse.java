package com.osen.reconciliation.infrastructure.web.reconciliation;

import java.time.Instant;

public record ProjectionStatusResponse(Instant lastEntryPostedAt) {}
