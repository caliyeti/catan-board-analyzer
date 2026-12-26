package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

// TODO: add opposite Terrain (or landTileId) so it knows which direction the harbor is rendered
public record Harbor(
    int id,
    int edgeId,
    HarborType type,
    List<Integer> intersectionIds
) {
    public Harbor {
        intersectionIds = intersectionIds == null ? List.of() : List.copyOf(intersectionIds);
    }
}