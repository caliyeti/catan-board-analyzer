package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

// TODO: add opposite Terrain (or landTileId) so it knows which direction the harbor is rendered

/**
 * Maritime trading harbor attached to a coastal {@link Path} edge and its two endpoint
 * intersections.
 *
 * @param id unique 1-based identifier of this harbor
 * @param edgeId identifier of the coastal {@link Path} edge carrying this harbor
 * @param type trade specialty offered by this harbor
 * @param intersectionIds immutable list of the two {@link Intersection} IDs granted access to this
 *     harbor
 */
public record Harbor(
    int id,
    int edgeId,
    HarborType type,
    List<Integer> intersectionIds
) {
    /**
     * Defensively copies {@code intersectionIds} into an immutable list, replacing {@code null}
     * with an empty list.
     */
    public Harbor {
        intersectionIds = intersectionIds == null ? List.of() : List.copyOf(intersectionIds);
    }
}