package com.caliyeti.catanboardanalyzer.model;

import java.util.List;
import java.util.Objects;

/**
 * Deduplicated hex edge connecting two distinct {@link Intersection} vertices, classified by
 * {@link PathType} and optionally carrying a coastal {@link Harbor}.
 *
 * @param id unique 1-based identifier of this path edge
 * @param type classification determining whether roads, ships, bridges, or harbors are permitted
 * @param startIntersectionId identifier of the first endpoint {@link Intersection}
 * @param endIntersectionId identifier of the second endpoint {@link Intersection} (distinct from
 *     {@code startIntersectionId})
 * @param adjacentHexTileIds immutable list of IDs of {@link HexTile}s bordering this edge (1 for
 *     perimeter coastal edges, 2 for interior edges)
 * @param harbor attached {@link Harbor}, or {@code null} if no harbor occupies this edge (only
 *     allowed when {@code type == PathType.COASTAL})
 */
public record Path(
        int id,
        PathType type,
        int startIntersectionId,
        int endIntersectionId,
        List<Integer> adjacentHexTileIds,
        Harbor harbor
) {
    /**
     * Validates path invariants and defensively copies {@code adjacentHexTileIds}.
     *
     * @throws NullPointerException if {@code type} is {@code null}
     * @throws IllegalArgumentException if {@code startIntersectionId == endIntersectionId}, or if a
     *     non-{@code null} {@code harbor} is attached to a non-{@link PathType#COASTAL} path
     */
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

    /**
     * Convenience factory for creating a {@link Path} without an attached harbor.
     *
     * @param id unique 1-based identifier of this path edge
     * @param type classification of this path edge
     * @param startIntersectionId first endpoint intersection ID
     * @param endIntersectionId second endpoint intersection ID
     * @param adjacentHexTileIds bordering hex tile IDs
     * @return a new {@link Path} with {@code harbor} set to {@code null}
     */
    public static Path of(
            int id,
            PathType type,
            int startIntersectionId,
            int endIntersectionId,
            List<Integer> adjacentHexTileIds
    ) {
        return new Path(id, type, startIntersectionId, endIntersectionId, adjacentHexTileIds, null);
    }

    /**
     * Resolves the {@link PathType} of an edge given its two adjacent terrains and whether the edge
     * crosses a river.
     *
     * @param first terrain on one side of the edge (may be {@code null} for the outer sea boundary)
     * @param second terrain on the opposite side of the edge (may be {@code null} for the outer sea
     *     boundary)
     * @param isRiverCrossing {@code true} if the edge spans a river crossing
     * @return the resolved {@link PathType}
     */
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
