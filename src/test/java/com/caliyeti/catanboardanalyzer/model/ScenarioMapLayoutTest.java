package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.caliyeti.catanboardanalyzer.model.ScenarioMapLayout.AxialCoord;
import com.caliyeti.catanboardanalyzer.model.ScenarioMapLayout.Point2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ScenarioMapLayoutTest {

  private static final double EPS = 1e-6;

  @Test
  void axialCoordRingComputesHexDistanceFromCenter() {
    assertEquals(0, new AxialCoord(0, 0).ring());
    assertEquals(1, new AxialCoord(1, 0).ring());
    assertEquals(1, new AxialCoord(-1, 1).ring());
    assertEquals(2, new AxialCoord(2, -1).ring());
    assertEquals(3, new AxialCoord(-2, -1).ring());
  }

  @Test
  void computeCentersOriginHexAndPlacesCornersAtHexRadiusForPointyAndFlat() {
    Map<Integer, AxialCoord> coords = new LinkedHashMap<>();
    coords.put(1, new AxialCoord(0, 0));
    coords.put(2, new AxialCoord(1, 0));

    Map<Integer, List<Integer>> tileCorners = new LinkedHashMap<>();
    tileCorners.put(1, List.of(1, 2, 3, 4, 5, 6));
    tileCorners.put(2, List.of(7, 8, 9, 2, 1, 10));

    double radius = 40.0;
    ScenarioMapLayout pointy =
        ScenarioMapLayout.compute("catan-3-4", "pointy", radius, 800.0, 600.0, coords, tileCorners);
    ScenarioMapLayout flat =
        ScenarioMapLayout.compute("catan-3-4", "flat", radius, 800.0, 600.0, coords, tileCorners);

    // Center hex (0,0) maps exactly to canvas center
    assertEquals(400.0, pointy.tileCenters().get(1).x(), EPS);
    assertEquals(300.0, pointy.tileCenters().get(1).y(), EPS);
    assertEquals(400.0, flat.tileCenters().get(1).x(), EPS);
    assertEquals(300.0, flat.tileCenters().get(1).y(), EPS);

    // Neighbor (1,0) differs between pointy (horizontal step sqrt(3)*r, dy=0) and flat (1.5*r, sqrt(3)/2*r)
    assertEquals(400.0 + Math.sqrt(3.0) * radius, pointy.tileCenters().get(2).x(), EPS);
    assertEquals(300.0, pointy.tileCenters().get(2).y(), EPS);

    assertEquals(400.0 + 1.5 * radius, flat.tileCenters().get(2).x(), EPS);
    assertEquals(300.0 + (Math.sqrt(3.0) / 2.0) * radius, flat.tileCenters().get(2).y(), EPS);
    assertNotEquals(pointy.tileCenters().get(2).y(), flat.tileCenters().get(2).y());

    // All 6 corners of center tile lie at distance == hexRadius from center
    for (int cornerId = 1; cornerId <= 6; cornerId++) {
      Point2D p = pointy.intersectionPoints().get(cornerId);
      double dist = Math.hypot(p.x() - 400.0, p.y() - 300.0);
      assertEquals(radius, dist, EPS);
    }

    // Shared corner IDs (1 and 2) are deduplicated into 10 unique intersections
    assertEquals(10, pointy.intersectionPoints().size());
    assertEquals(10, flat.intersectionPoints().size());

    // Returned maps are immutable
    assertThrows(
        UnsupportedOperationException.class,
        () -> pointy.tileCenters().put(99, new Point2D(0, 0)));
  }
}
