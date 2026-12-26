package com.caliyeti.catanboardanalyzer.model;

public enum PathType {
    INLAND,
    COASTAL,
    SEA,
    RIVER;

    public boolean allowsRoad() {
        return this == INLAND || this == COASTAL;
    }

    public boolean allowsShip() {
        return this == COASTAL || this == SEA;
    }

    public boolean allowsBridge() {
        return this == RIVER;
    }

    public boolean allowsHarbor() {
        return this == COASTAL;
    }
}
