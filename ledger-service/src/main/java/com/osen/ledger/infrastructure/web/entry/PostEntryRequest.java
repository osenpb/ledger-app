package com.osen.ledger.infrastructure.web.entry;

import com.osen.ledger.domain.journal.NewEntry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** {@code metadata.adjusts = <id de operación>} hace que el asiento cuente como corrección de esa operación al conciliar. */
public record PostEntryRequest(
        @NotBlank @Size(max = 60) String sourceSystem,
        @NotBlank @Size(max = 120) String externalId,
        @NotBlank @Size(max = 255) String description,
        @NotNull Instant occurredAt,
        @NotNull @Size(min = 2, max = 100) List<@NotNull @Valid LineRequest> lines,
        Map<String, String> metadata) {

    public NewEntry toDomain() {
        return new NewEntry(
                sourceSystem,
                externalId,
                description,
                occurredAt,
                lines.stream().map(LineRequest::toDomain).toList(),
                Objects.requireNonNullElse(metadata, Map.of()));
    }
}
