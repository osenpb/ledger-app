package com.osen.ledger.infrastructure.web.period;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record ClosePeriodRequest(@NotNull Instant through, @Size(max = 500) String note) {}
