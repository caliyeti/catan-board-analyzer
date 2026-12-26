package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

public record Intersection(
        int id,
        double x,
        double y,
        List<Integer> adjacentHexTileIds,
        List<Integer> adjacentPathIds
) {
    public Intersection {
        adjacentHexTileIds = adjacentHexTileIds == null ? List.of() : List.copyOf(adjacentHexTileIds);
        adjacentPathIds = adjacentPathIds == null ? List.of() : List.copyOf(adjacentPathIds);
    }
}
