package com.caliyeti.catanboardanalyzer.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Precomputed 2D canvas coordinates for all hex tile centers and corner intersections of a
 * scenario given a specific orientation, hex radius, and canvas size.
 *
 * @param scenarioId canonical scenario identifier key
 * @param orientation hex orientation ({@code "pointy"} or {@code "flat"})
 * @param hexRadius outer radius of each hexagon in pixels
 * @param canvasWidth target canvas width in pixels
 * @param canvasHeight target canvas height in pixels
 * @param tileAxialCoords immutable map from hex tile ID to its {@link AxialCoord}
 * @param tileCenters immutable map from hex tile ID to its computed center {@link Point2D}
 * @param intersectionPoints immutable map from intersection ID to its computed corner
 *     {@link Point2D}
 */
public record ScenarioMapLayout(
    String scenarioId,
    String orientation,
    double hexRadius,
    double canvasWidth,
    double canvasHeight,
    Map<Integer, AxialCoord> tileAxialCoords,
    Map<Integer, Point2D> tileCenters,
    Map<Integer, Point2D> intersectionPoints
) {
    private static final double SQRT_3 = Math.sqrt(3.0);

    /**
     * Defensively copies coordinate maps into immutable maps.
     */
    public ScenarioMapLayout {
        tileAxialCoords = Map.copyOf(tileAxialCoords);
        tileCenters = Map.copyOf(tileCenters);
        intersectionPoints = Map.copyOf(intersectionPoints);
    }

    /**
     * Axial hexagonal grid coordinates {@code (q, r)} where the third cube coordinate is implicitly
     * {@code s = -q - r}.
     *
     * @param q axial column coordinate
     * @param r axial row coordinate
     */
    public record AxialCoord(int q, int r) {
        /**
         * Returns the hexagonal radial distance (ring index) from the board center {@code (0, 0)}.
         *
         * @return non-negative ring index ({@code 0} at the center)
         */
        public int ring() {
            int s = -q - r;
            return Math.max(Math.abs(q), Math.max(Math.abs(r), Math.abs(s)));
        }
    }

    /**
     * Immutable 2D coordinate in canvas pixel space.
     *
     * @param x horizontal pixel coordinate
     * @param y vertical pixel coordinate
     */
    public record Point2D(double x, double y) {}

    /**
     * Computes pixel coordinates for every tile center and intersection ID using the given
     * orientation, hex radius, and canvas dimensions.
     *
     * <p>Topology corner ordering in {@code tileIntersectionIds} follows the canonical pointy-top
     * hexagon ({@code i = 0..5} clockwise starting at {@code -30°}). When {@code orientation} is
     * {@code "flat"}, both the axial grid and every canonical hexagon corner rotate {@code +30°}
     * clockwise ({@code 60° * i}) so tile, intersection, and path IDs remain orientation-invariant.
     *
     * @param scenarioId canonical scenario identifier key
     * @param orientation hex orientation ({@code "flat"} for flat-top hexes; any other value uses
     *     the canonical pointy-top layout)
     * @param hexRadius outer radius of each hexagon in pixels
     * @param canvasWidth target canvas width in pixels
     * @param canvasHeight target canvas height in pixels
     * @param tileAxialCoords map from hex tile ID to axial coordinates
     * @param tileIntersectionIds map from hex tile ID to its six ordered canonical pointy-top
     *     corner intersection IDs
     * @return computed {@link ScenarioMapLayout} containing tile centers and intersection points
     */
    public static ScenarioMapLayout compute(
            String scenarioId,
            String orientation,
            double hexRadius,
            double canvasWidth,
            double canvasHeight,
            Map<Integer, AxialCoord> tileAxialCoords,
            Map<Integer, List<Integer>> tileIntersectionIds
    ) {
        boolean isFlat = "flat".equalsIgnoreCase(orientation);
        double originX = canvasWidth / 2.0;
        double originY = canvasHeight / 2.0;

        Map<Integer, Point2D> tileCenters = new LinkedHashMap<>();
        Map<Integer, Point2D> intersectionPoints = new LinkedHashMap<>();

        for (Map.Entry<Integer, AxialCoord> entry : tileAxialCoords.entrySet()) {
            int tileId = entry.getKey();
            AxialCoord coord = entry.getValue();

            double cx = originX + hexRadius * (isFlat
                    ? (1.5 * coord.q())
                    : (SQRT_3 * coord.q() + SQRT_3 / 2.0 * coord.r()));

            double cy = originY + hexRadius * (isFlat
                    ? (SQRT_3 / 2.0 * coord.q() + SQRT_3 * coord.r())
                    : (1.5 * coord.r()));

            tileCenters.put(tileId, new Point2D(cx, cy));

            List<Integer> cornerIds = tileIntersectionIds.get(tileId);
            if (cornerIds != null) {
                for (int i = 0; i < cornerIds.size(); i++) {
                    int cornerId = cornerIds.get(i);
                    if (!intersectionPoints.containsKey(cornerId)) {
                        // Canonical hexagon is pointy-top (corners at 60°*i - 30°); flat-top
                        // rotates the canonical hexagon +30° clockwise (corners at 60°*i).
                        double angleDeg = isFlat ? (60.0 * i) : (60.0 * i - 30.0);
                        double angleRad = Math.toRadians(angleDeg);
                        double px = cx + hexRadius * Math.cos(angleRad);
                        double py = cy + hexRadius * Math.sin(angleRad);
                        intersectionPoints.put(cornerId, new Point2D(px, py));
                    }
                }
            }
        }

        return new ScenarioMapLayout(
                scenarioId,
                orientation,
                hexRadius,
                canvasWidth,
                canvasHeight,
                tileAxialCoords,
                tileCenters,
                intersectionPoints
        );
    }
}
