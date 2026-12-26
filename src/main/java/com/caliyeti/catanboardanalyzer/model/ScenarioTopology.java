package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

public record ScenarioTopology(
    String scenarioId,
    List<HexTileTopology> hexTiles,
    List<IntersectionTopology> intersections,
    List<PathTopology> paths
) {
    public ScenarioTopology {
        hexTiles = List.copyOf(hexTiles);
        intersections = List.copyOf(intersections);
        paths = List.copyOf(paths);
    }

    public record HexTileTopology(
        int id,
        List<Integer> intersectionIds
    ) {
        public HexTileTopology {
            intersectionIds = List.copyOf(intersectionIds);
        }
    }

    public record IntersectionTopology(
        int id,
        List<Integer> adjacentHexTileIds,
        List<Integer> adjacentPathIds
    ) {
        public IntersectionTopology {
            adjacentHexTileIds = List.copyOf(adjacentHexTileIds);
            adjacentPathIds = List.copyOf(adjacentPathIds);
        }
    }

    public record PathTopology(
        int id,
        PathType type, // INLAND, COASTAL, SEA, RIVER
        int startIntersectionId,
        int endIntersectionId,
        List<Integer> adjacentHexTileIds
    ) {
        public PathTopology {
            adjacentHexTileIds = List.copyOf(adjacentHexTileIds);
        }
    }
}
