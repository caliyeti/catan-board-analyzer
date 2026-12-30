package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PathTest {

  @Test
  void pathTypeCapabilitiesMatchRules() {
    assertTrue(PathType.INLAND.allowsRoad());
    assertFalse(PathType.INLAND.allowsShip());
    assertFalse(PathType.INLAND.allowsBridge());
    assertFalse(PathType.INLAND.allowsHarbor());

    assertTrue(PathType.COASTAL.allowsRoad());
    assertTrue(PathType.COASTAL.allowsShip());
    assertFalse(PathType.COASTAL.allowsBridge());
    assertTrue(PathType.COASTAL.allowsHarbor());

    assertFalse(PathType.SEA.allowsRoad());
    assertTrue(PathType.SEA.allowsShip());
    assertFalse(PathType.SEA.allowsBridge());
    assertFalse(PathType.SEA.allowsHarbor());

    assertFalse(PathType.RIVER.allowsRoad());
    assertFalse(PathType.RIVER.allowsShip());
    assertTrue(PathType.RIVER.allowsBridge());
    assertFalse(PathType.RIVER.allowsHarbor());
  }

  @Test
  void pathRejectsNullTypeEqualEndpointsAndNonCoastalHarbor() {
    Harbor harbor = new Harbor(1, 10, HarborType.GENERIC, List.of(1, 2));

    assertThrows(
        NullPointerException.class, () -> new Path(1, null, 1, 2, List.of(1), null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Path(1, PathType.INLAND, 5, 5, List.of(1, 2), null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Path(1, PathType.INLAND, 1, 2, List.of(1, 2), harbor));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Path(1, PathType.SEA, 1, 2, List.of(1), harbor));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Path(1, PathType.RIVER, 1, 2, List.of(1, 2), harbor));
  }

  @Test
  void pathAllowsHarborOnCoastalAndDefensivelyCopiesTiles() {
    Harbor harbor = new Harbor(1, 10, HarborType.WOOD, List.of(1, 2));
    List<Integer> mutableTiles = new ArrayList<>(List.of(3));
    Path coastal = new Path(10, PathType.COASTAL, 1, 2, mutableTiles, harbor);
    mutableTiles.add(99);

    assertEquals(List.of(3), coastal.adjacentHexTileIds());
    assertEquals(harbor, coastal.harbor());
    assertThrows(
        UnsupportedOperationException.class, () -> coastal.adjacentHexTileIds().add(4));

    Path withoutHarbor = Path.of(11, PathType.INLAND, 2, 3, null);
    assertNull(withoutHarbor.harbor());
    assertTrue(withoutHarbor.adjacentHexTileIds().isEmpty());
  }

  @Test
  void pathResolveTypeClassifiesLandSeaCoastAndRiverCorrectly() {
    assertEquals(PathType.RIVER, Path.resolveType(Terrain.FOREST, Terrain.HILLS, true));
    assertEquals(PathType.RIVER, Path.resolveType(Terrain.SEA, Terrain.SEA, true));
    assertEquals(PathType.INLAND, Path.resolveType(Terrain.FOREST, Terrain.DESERT, false));
    assertEquals(PathType.COASTAL, Path.resolveType(Terrain.FOREST, Terrain.SEA, false));
    assertEquals(PathType.COASTAL, Path.resolveType(Terrain.HILLS, null, false));
    assertEquals(PathType.COASTAL, Path.resolveType(null, Terrain.MOUNTAINS, false));
    assertEquals(PathType.SEA, Path.resolveType(Terrain.SEA, Terrain.SEA, false));
    assertEquals(PathType.SEA, Path.resolveType(Terrain.SEA, null, false));
    assertEquals(PathType.SEA, Path.resolveType(null, null, false));
  }
}
