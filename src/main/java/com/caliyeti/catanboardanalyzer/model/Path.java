package com.caliyeti.catanboardanalyzer.model;

import java.util.List;
import java.util.Objects;

public record Path(
        int id,
        PathType type,
        int startIntersectionId,
        int endIntersectionId,
        List<Integer> adjacentHexTileIds,
        Harbor harbor // nullable; present only when type == PathType.COASTAL and a port is attached
) {
    public Path {
        Objects.requireNonNull(type, "type must not be null");
        if (startIntersectionId == endIntersectionId) {
            throw new IllegalArgumentException("startIntersectionId and endIntersectionId must differ");
        }
        adjacentHexTileIds = adjacentHexTileIds == null ? List.of() : List.copyOf(adjacentHexTileIds);

        if (harbor != null && type != PathType.COASTAL) {
            throw new IllegalArgumentException("Harbors can only be attached to COASTAL paths");
        }
    }

    public static Path of(
            int id,
            PathType type,
            int startIntersectionId,
            int endIntersectionId,
            List<Integer> adjacentHexTileIds
    ) {
        return new Path(id, type, startIntersectionId, endIntersectionId, adjacentHexTileIds, null);
    }

    public static PathType resolveType(Terrain first, Terrain second, boolean isRiverCrossing) {
        if (isRiverCrossing) {
            return PathType.RIVER;
        }
        boolean firstIsLand = first != null && first.isLand();
        boolean secondIsLand = second != null && second.isLand();

        if (!firstIsLand && !secondIsLand) {
            return PathType.SEA;
        }
        if (firstIsLand && secondIsLand) {
            return PathType.INLAND;
        }
        return PathType.COASTAL;
    }
}
