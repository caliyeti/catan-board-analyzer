package com.caliyeti.catanboardanalyzer.model;

import java.util.List;

public record HexTile(
        int id,                        // Unique ID of the HexTile
        int q,                         // Axial column coordinate (used for grid math and neighbor lookups)
        int r,                         // Axial row coordinate (together with q, uniquely identifies position; 0,0 is center)
        Terrain terrain,               // Terrain type
        Integer numberToken,           // Dice roll number (2–12), nullable for non-producing tiles (e.g., DESERT, SEA)
        double centerX,                // Center X pixel coordinate on the canvas
        double centerY,                // Center Y pixel coordinate on the canvas
        List<Integer> intersectionIds  // 6 ordered Intersection IDs referencing Board.intersections
) {
    public HexTile {
        intersectionIds = intersectionIds == null ? List.of() : List.copyOf(intersectionIds);
    }
}
