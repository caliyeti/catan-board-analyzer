package com.caliyeti.catanboardanalyzer.model;

/**
 * Supported Catan board scenarios mapped to their canonical API identifier keys.
 */
public enum Scenario {
    /** Standard 3–4 player base Catan island (19 land hexes, 9 harbors). */
    CATAN_3_4("catan-3-4"),
    /** Extended 5–6 player Catan island (30 land hexes, 11 harbors). */
    CATAN_5_6("catan-5-6");

    private final String key;

    Scenario(String key) {
        this.key = key;
    }

    /**
     * Returns the canonical lowercase string key used in REST API parameters and DTOs.
     *
     * @return scenario identifier key (for example {@code "catan-3-4"})
     */
    public String key() {
        return key;
    }

    /**
     * Resolves a {@link Scenario} from its case-insensitive string key, defaulting to
     * {@link #CATAN_3_4} when {@code key} is {@code null}.
     *
     * @param key scenario key string, or {@code null} to use the default scenario
     * @return the matching {@link Scenario} constant
     * @throws IllegalArgumentException if {@code key} does not match any supported scenario
     */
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