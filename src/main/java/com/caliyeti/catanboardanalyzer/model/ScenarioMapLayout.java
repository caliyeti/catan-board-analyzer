package com.caliyeti.catanboardanalyzer.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ScenarioMapLayout(
    String scenarioId,
    String orientation,          // "pointy" or "flat"
    double hexRadius,
    double canvasWidth,
    double canvasHeight,
    Map<Integer, AxialCoord> tileAxialCoords,
    Map<Integer, Point2D> tileCenters,
    Map<Integer, Point2D> intersectionPoints
) {
    private static final double SQRT_3 = Math.sqrt(3.0);

    public ScenarioMapLayout {
        tileAxialCoords = Map.copyOf(tileAxialCoords);
        tileCenters = Map.copyOf(tileCenters);
        intersectionPoints = Map.copyOf(intersectionPoints);
    }

    public record AxialCoord(int q, int r) {
        /** Radial distance (ring index) from the board center (0, 0). */
        public int ring() {
            int s = -q - r;
            return Math.max(Math.abs(q), Math.max(Math.abs(r), Math.abs(s)));
        }
    }

    public record Point2D(double x, double y) {}

    /**
     * Computes pixel coordinates for every tile center and intersection ID
     * using the given orientation, hexRadius, and canvas dimensions.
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
