package com.caliyeti.catanboardanalyzer.model;

/**
 * Terrain types supported across base Catan and expansion scenarios, together with helper
 * predicates for land classification and number-token eligibility.
 */
public enum Terrain {
    // Base Game (Catan 3-4P & 5-6P)
    /** Forest hex producing lumber (wood). */
    FOREST,
    /** Pasture hex producing wool (sheep). */
    PASTURE,
    /** Fields hex producing grain (wheat). */
    FIELDS,
    /** Hills hex producing brick. */
    HILLS,
    /** Mountains hex producing ore. */
    MOUNTAINS,
    /** Desert hex that produces no resources and starts with the robber. */
    DESERT,

    // Seafarers Expansion
    /** Open sea hex (water tile; not land and does not hold a number token). */
    SEA,
    /** Gold Field / Gold River hex that produces any player-chosen resource. */
    GOLD,
    /** Unexplored fog hex that flips to reveal land or sea during play. */
    FOG,

    // Traders & Barbarians / Cities & Knights / Explorers & Pirates
    /** River hex from The Rivers of Catan producing gold or resources. */
    RIVER,
    /** Swamp hex used in Great River, Fishermen, or custom scenarios. */
    SWAMP,
    /** Lake hex from The Fishermen of Catan (water tile producing fish tokens). */
    LAKE,
    /** Volcano scenario hex producing any resource with eruption risk. */
    VOLCANO,
    /** Jungle scenario hex producing discovery tokens. */
    JUNGLE,
    /** Iceberg scenario hex (water/impassable tile with special rules). */
    ICEBERG;

    /**
     * Returns whether this terrain counts as land for {@link PathType#INLAND} versus
     * {@link PathType#COASTAL} edge classification.
     *
     * @return {@code true} if this terrain is a land hex; {@code false} for {@link #SEA},
     *     {@link #LAKE}, {@link #FOG}, and {@link #ICEBERG}
     */
    public boolean isLand() {
        return switch (this) {
            case SEA, LAKE, FOG, ICEBERG -> false;
            default -> true;
        };
    }

    /**
     * Returns whether this terrain can hold a dice-roll number token ({@code 2}–{@code 12}).
     *
     * @return {@code true} if a number token may be placed on this terrain; {@code false} for
     *     {@link #DESERT}, {@link #SEA}, {@link #FOG}, {@link #LAKE}, and {@link #ICEBERG}
     */
    public boolean acceptsNumberToken() {
        return switch (this) {
            case DESERT, SEA, FOG, LAKE, ICEBERG -> false;
            default -> true;
        };
    }
}