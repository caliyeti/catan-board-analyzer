package com.caliyeti.catanboardanalyzer.model;

/**
 * Classification of hex edges determining which structures and maritime features may be placed on a
 * {@link Path}.
 */
public enum PathType {
    /** Interior edge between two land tiles (supports roads). */
    INLAND,
    /** Shoreline edge bordering land and sea (supports roads, ships, and harbors). */
    COASTAL,
    /** Open-water edge bordering only sea/water tiles (supports ships). */
    SEA,
    /** River crossing edge (supports bridges). */
    RIVER;

    /**
     * Returns whether a road may be built along this path type.
     *
     * @return {@code true} for {@link #INLAND} and {@link #COASTAL} paths
     */
    public boolean allowsRoad() {
        return this == INLAND || this == COASTAL;
    }

    /**
     * Returns whether a ship may be placed along this path type.
     *
     * @return {@code true} for {@link #COASTAL} and {@link #SEA} paths
     */
    public boolean allowsShip() {
        return this == COASTAL || this == SEA;
    }

    /**
     * Returns whether a bridge may be built across this path type.
     *
     * @return {@code true} for {@link #RIVER} paths
     */
    public boolean allowsBridge() {
        return this == RIVER;
    }

    /**
     * Returns whether a maritime harbor may be attached to this path type.
     *
     * @return {@code true} for {@link #COASTAL} paths
     */
    public boolean allowsHarbor() {
        return this == COASTAL;
    }
}
