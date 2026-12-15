package com.osen.reconciliation.domain;

import java.util.Currency;
import java.util.Map;

/** Decimales permitidos por moneda: los de ISO 4217 (PEN 2, JPY 0, CLF 4...) y 2 si no se conoce. */
public final class Currencies {

    private static final Map<String, Integer> EXTRA = Map.of("BTC", 8);
    private static final int DEFAULT_SCALE = 2;

    private Currencies() {}

    public static int scale(String code) {
        Integer extra = EXTRA.get(code);
        if (extra != null) {
            return extra;
        }
        try {
            int digits = Currency.getInstance(code).getDefaultFractionDigits();
            return digits >= 0 ? digits : DEFAULT_SCALE;
        } catch (IllegalArgumentException unknown) {
            return DEFAULT_SCALE;
        }
    }
}
