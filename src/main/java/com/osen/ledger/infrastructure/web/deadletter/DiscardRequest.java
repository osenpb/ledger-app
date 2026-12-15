package com.osen.ledger.infrastructure.web.deadletter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DiscardRequest(@NotBlank @Size(max = 500) String note) {}
