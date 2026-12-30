package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

/**
 * Single hexagonal board tile combining axial grid coordinates, terrain assignment, optional
 * dice-roll number token, canvas pixel center, and ordered corner intersection IDs.
 *
 * @param id unique 1-based identifier of this hex tile
 * @param q axial column coordinate used for hexagonal grid math and neighbor lookups
 * @param r axial row coordinate (together with {@code q}, uniquely identifies position; {@code 0,0}
 *     is the board center)
 * @param terrain assigned {@link Terrain} type for this tile
 * @param numberToken dice-roll production number ({@code 2}–{@code 12}), or {@code null} for
 *     non-producing tiles such as {@link Terrain#DESERT} or {@link Terrain#SEA}
 * @param centerX horizontal center coordinate in canvas pixels
 * @param centerY vertical center coordinate in canvas pixels
 * @param intersectionIds six ordered {@link Intersection} IDs referencing
 *     {@link Board#intersections()}
 */
public record HexTile(
        int id,
        int q,
        int r,
        Terrain terrain,
        Integer numberToken,
        double centerX,
        double centerY,
        List<Integer> intersectionIds
) {
    /**
     * Defensively copies {@code intersectionIds} into an immutable list, replacing {@code null}
     * with an empty list.
     */
    public HexTile {
        intersectionIds = intersectionIds == null ? List.of() : List.copyOf(intersectionIds);
    }
}
