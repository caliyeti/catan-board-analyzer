package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

/**
 * Deduplicated corner vertex shared by up to three adjacent hex tiles where settlements and cities
 * can be built.
 *
 * @param id unique 1-based identifier of this intersection
 * @param x horizontal position in canvas pixels
 * @param y vertical position in canvas pixels
 * @param adjacentHexTileIds immutable list of IDs of {@link HexTile}s touching this intersection
 * @param adjacentPathIds immutable list of IDs of {@link Path} edges incident to this intersection
 */
public record Intersection(
        int id,
        double x,
        double y,
        List<Integer> adjacentHexTileIds,
        List<Integer> adjacentPathIds
) {
    /**
     * Defensively copies adjacency lists into immutable lists, replacing {@code null} with an empty
     * list.
     */
    public Intersection {
        adjacentHexTileIds = adjacentHexTileIds == null ? List.of() : List.copyOf(adjacentHexTileIds);
        adjacentPathIds = adjacentPathIds == null ? List.of() : List.copyOf(adjacentPathIds);
    }
}
