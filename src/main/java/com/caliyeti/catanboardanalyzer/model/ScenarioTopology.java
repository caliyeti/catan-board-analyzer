package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

/**
 * Static, orientation-independent graph topology for a Catan scenario, defining canonical IDs and
 * adjacency relationships for hex tiles, intersections, and path edges.
 *
 * @param scenarioId canonical scenario identifier key
 * @param hexTiles immutable list of static {@link HexTileTopology} entries
 * @param intersections immutable list of deduplicated {@link IntersectionTopology} vertices
 * @param paths immutable list of deduplicated {@link PathTopology} edges
 */
public record ScenarioTopology(
    String scenarioId,
    List<HexTileTopology> hexTiles,
    List<IntersectionTopology> intersections,
    List<PathTopology> paths
) {
    /**
     * Defensively copies topology collections into immutable lists.
     */
    public ScenarioTopology {
        hexTiles = List.copyOf(hexTiles);
        intersections = List.copyOf(intersections);
        paths = List.copyOf(paths);
    }

    /**
     * Static topology descriptor for a single hex tile and its six ordered corner intersections.
     *
     * <p>Corner indices {@code 0..5} follow the canonical pointy-top hexagon clockwise starting at
     * top-right ({@code -30°}), with canonical edge {@code i} connecting corner {@code i} to
     * {@code (i + 1) % 6}.
     *
     * @param id unique 1-based hex tile ID
     * @param intersectionIds immutable list of six ordered canonical pointy-top corner intersection
     *     IDs
     */
    public record HexTileTopology(
        int id,
        List<Integer> intersectionIds
    ) {
        /**
         * Defensively copies {@code intersectionIds} into an immutable list.
         */
        public HexTileTopology {
            intersectionIds = List.copyOf(intersectionIds);
        }
    }

    /**
     * Static topology descriptor for a deduplicated corner vertex and its incident tiles and paths.
     *
     * @param id unique 1-based intersection ID
     * @param adjacentHexTileIds immutable list of touching hex tile IDs
     * @param adjacentPathIds immutable list of incident path edge IDs
     */
    public record IntersectionTopology(
        int id,
        List<Integer> adjacentHexTileIds,
        List<Integer> adjacentPathIds
    ) {
        /**
         * Defensively copies adjacency lists into immutable lists.
         */
        public IntersectionTopology {
            adjacentHexTileIds = List.copyOf(adjacentHexTileIds);
            adjacentPathIds = List.copyOf(adjacentPathIds);
        }
    }

    /**
     * Static topology descriptor for a deduplicated edge connecting two intersections.
     *
     * @param id unique 1-based path edge ID
     * @param type edge classification ({@link PathType#INLAND}, {@link PathType#COASTAL},
     *     {@link PathType#SEA}, or {@link PathType#RIVER})
     * @param startIntersectionId first endpoint intersection ID
     * @param endIntersectionId second endpoint intersection ID
     * @param adjacentHexTileIds immutable list of bordering hex tile IDs
     */
    public record PathTopology(
        int id,
        PathType type,
        int startIntersectionId,
        int endIntersectionId,
        List<Integer> adjacentHexTileIds
    ) {
        /**
         * Defensively copies {@code adjacentHexTileIds} into an immutable list.
         */
        public PathTopology {
            adjacentHexTileIds = List.copyOf(adjacentHexTileIds);
        }
    }
}
