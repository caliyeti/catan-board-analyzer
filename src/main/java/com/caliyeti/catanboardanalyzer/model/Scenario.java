package com.caliyeti.catanboardanalyzer.model;

public enum Scenario {
    CATAN_3_4("catan-3-4"),
    CATAN_5_6("catan-5-6");

    private final String key;

    Scenario(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Scenario fromKey(String key) {
        if (key == null) {
            return CATAN_3_4;
        }
        for (Scenario scenario : values()) {
            if (scenario.key.equalsIgnoreCase(key.trim())) {
                return scenario;
            }
        }
        throw new IllegalArgumentException("Unsupported scenario: " + key);
    }
}