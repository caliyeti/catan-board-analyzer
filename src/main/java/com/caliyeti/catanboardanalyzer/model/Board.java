package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

// TODO: calculate the max height and width in terms of hexRadius needed for different scenarios
public record Board(
        String orientation,
        String scenario,
        long seed,
        double hexRadius,
        double canvasWidth,
        double canvasHeight,
        List<HexTile> hexTiles,
        List<Intersection> intersections,
        List<Harbor> harbors,
        List<Path> paths
) {
    public Board {
        hexTiles = hexTiles == null ? List.of() : List.copyOf(hexTiles);
        intersections = intersections == null ? List.of() : List.copyOf(intersections);
        harbors = harbors == null ? List.of() : List.copyOf(harbors);
        paths = paths == null ? List.of() : List.copyOf(paths);
    }

    public List<Path> getPathsByType(PathType type) {
        return paths.stream()
                .filter(path -> path.type() == type)
                .toList();
    }
}
