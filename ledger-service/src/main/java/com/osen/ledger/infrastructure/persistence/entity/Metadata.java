package com.osen.ledger.infrastructure.persistence.entity;

import java.util.Map;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

public final class Metadata {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<Map<String, String>> TYPE = new TypeReference<>() {};

    private Metadata() {}

    public static String write(Map<String, String> metadata) {
        return metadata.isEmpty() ? null : JSON.writeValueAsString(metadata);
    }

    public static Map<String, String> parse(String text) {
        return text == null || text.isBlank() ? Map.of() : JSON.readValue(text, TYPE);
    }
}
