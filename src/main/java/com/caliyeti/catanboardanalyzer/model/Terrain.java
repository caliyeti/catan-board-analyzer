package com.caliyeti.catanboardanalyzer.model;

public enum Terrain {
    // Base Game (Catan 3-4P & 5-6P)
    FOREST,
    PASTURE,
    FIELDS,
    HILLS,
    MOUNTAINS,
    DESERT,

    // Seafarers Expansion
    SEA,
    GOLD,          // Gold Field / Gold River (produces any resource)
    FOG,           // Unexplored fog hex (flips to reveal land or sea)

    // Traders & Barbarians / Cities & Knights / Explorers & Pirates
    RIVER,         // The Rivers of Catan (gold-producing river hexes)
    SWAMP,         // Great River / Fishermen / custom scenarios
    LAKE,          // The Fishermen of Catan (produces fish)
    VOLCANO,       // Official promo / scenario hex (produces any resource, risky eruption)
    JUNGLE,        // Official scenario hex (produces discovery tokens)
    ICEBERG;       // Official / fan scenarios (impassable or special rules)

    /**
     * Returns true if this hex is a land hexTile that counts toward INLAND/COASTAL edge classification.
     */
    public boolean isLand() {
        return switch (this) {
            case SEA, LAKE, FOG, ICEBERG -> false;
            default -> true;
        };
    }

    /**
     * Returns true if this hex can hold a number token (2-12).
     */
    public boolean acceptsNumberToken() {
        return switch (this) {
            case DESERT, SEA, FOG, LAKE, ICEBERG -> false;
            default -> true;
        };
    }
}