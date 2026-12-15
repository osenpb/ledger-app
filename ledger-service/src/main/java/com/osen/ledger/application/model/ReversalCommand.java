package com.osen.ledger.application.model;

import java.time.Instant;

/**
 * Sin {@code sourceSystem} la reversa hereda el del asiento original, y sin {@code externalId} usa
 * {@code reversal:<id del original>}: así sigue contando para la conciliación de ese sistema, restando lo que reversa.
 */
public record ReversalCommand(String sourceSystem, String externalId, String description, Instant occurredAt) {}
