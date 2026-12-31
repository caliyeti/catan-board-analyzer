package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

// TODO: calculate the max height and width in terms of hexRadius needed for different scenarios

/**
 * Immutable snapshot of a generated Catan board, including its rendering parameters and full graph
 * of hex tiles, intersections, harbors, and paths.
 *
 * @param orientation hex orientation used to compute coordinates ({@code "pointy"} or
 *     {@code "flat"})
 * @param scenario canonical scenario key (for example {@code "catan-3-4"} or {@code "catan-5-6"})
 * @param seed canonical seed string used to shuffle terrains, number tokens, and harbors (either a
 *     numeric {@code Long} string or an arbitrary named seed)
 * @param hexRadius hex radius in pixels used during layout computation
 * @param canvasWidth canvas width in pixels used to center the board
 * @param canvasHeight canvas height in pixels used to center the board
 * @param hexTiles immutable list of {@link HexTile} instances on the board
 * @param intersections immutable list of deduplicated {@link Intersection} vertices
 * @param harbors immutable list of placed {@link Harbor} instances
 * @param paths immutable list of deduplicated {@link Path} edges connecting intersections
 */
public record Board(
        String orientation,
        String scenario,
        String seed,
        double hexRadius,
        double canvasWidth,
        double canvasHeight,
        List<HexTile> hexTiles,
        List<Intersection> intersections,
        List<Harbor> harbors,
        List<Path> paths
) {
    /**
     * Defensively copies collection components into immutable lists, replacing {@code null} with an
     * empty list.
     */
    public Board {
        hexTiles = hexTiles == null ? List.of() : List.copyOf(hexTiles);
        intersections = intersections == null ? List.of() : List.copyOf(intersections);
        harbors = harbors == null ? List.of() : List.copyOf(harbors);
        paths = paths == null ? List.of() : List.copyOf(paths);
    }

    /**
     * Returns all paths on this board matching the specified {@link PathType}.
     *
     * @param type path classification to filter by
     * @return immutable list of matching {@link Path} records
     */
    public List<Path> getPathsByType(PathType type) {
        return paths.stream()
                .filter(path -> path.type() == type)
                .toList();
    }
}
