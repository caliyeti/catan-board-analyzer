package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BoardRecordTest {

  @Test
  void boardHandlesNullCollectionsAndDefensiveCopies() {
    Board emptyBoard = new Board("pointy", "catan-3-4", "1", 38.0, 600.0, 600.0, null, null, null, null);
    assertTrue(emptyBoard.hexTiles().isEmpty());
    assertTrue(emptyBoard.intersections().isEmpty());
    assertTrue(emptyBoard.harbors().isEmpty());
    assertTrue(emptyBoard.paths().isEmpty());

    Path inland = Path.of(1, PathType.INLAND, 1, 2, List.of(1, 2));
    Path coastal = Path.of(2, PathType.COASTAL, 2, 3, List.of(1));
    List<Path> mutablePaths = new ArrayList<>(List.of(inland, coastal));

    Board board =
        new Board("pointy", "catan-3-4", "1", 38.0, 600.0, 600.0, List.of(), List.of(), List.of(), mutablePaths);
    mutablePaths.clear();

    assertEquals(2, board.paths().size());
    assertEquals(List.of(inland), board.getPathsByType(PathType.INLAND));
    assertEquals(List.of(coastal), board.getPathsByType(PathType.COASTAL));
    assertTrue(board.getPathsByType(PathType.SEA).isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> board.paths().add(inland));
  }

  @Test
  void hexTileIntersectionAndHarborDefensivelyCopyLists() {
    List<Integer> ids = new ArrayList<>(List.of(1, 2, 3));
    HexTile tile = new HexTile(1, 0, 0, Terrain.FOREST, 6, 300.0, 300.0, ids);
    Intersection intersection = new Intersection(1, 300.0, 262.0, ids, ids);
    Harbor harbor = new Harbor(1, 10, HarborType.ORE, ids);
    ids.add(99);

    assertEquals(List.of(1, 2, 3), tile.intersectionIds());
    assertEquals(List.of(1, 2, 3), intersection.adjacentHexTileIds());
    assertEquals(List.of(1, 2, 3), intersection.adjacentPathIds());
    assertEquals(List.of(1, 2, 3), harbor.intersectionIds());

    assertTrue(new HexTile(2, 0, 0, Terrain.DESERT, null, 0, 0, null).intersectionIds().isEmpty());
    assertTrue(new Intersection(2, 0, 0, null, null).adjacentHexTileIds().isEmpty());
    assertTrue(new Harbor(2, 11, HarborType.GENERIC, null).intersectionIds().isEmpty());
  }

  @Test
  void scenarioPoolsDefensivelyCopiesAndTalliesListsDeterministically() {
    Board boardWithNullPools =
        new Board(
            "pointy", "catan-3-4", "1", 38.0, 600.0, 600.0, List.of(), List.of(), List.of(),
            List.of(), null);
    assertEquals(ScenarioPools.empty(), boardWithNullPools.expectedPools());

    ScenarioPools pools =
        ScenarioPools.fromLists(
            List.of("FOREST", "FOREST", "DESERT"),
            List.of(8, 2, 8),
            List.of(ScenarioPool.HarborType.GENERIC, ScenarioPool.HarborType.WOOD));

    assertEquals(2, pools.terrains().get("FOREST"));
    assertEquals(1, pools.terrains().get("DESERT"));
    assertEquals(List.of(2, 8), new ArrayList<>(pools.numberTokens().keySet()));
    assertEquals(1, pools.numberTokens().get(2));
    assertEquals(2, pools.numberTokens().get(8));
    assertEquals(1, pools.harbors().get("GENERIC"));
    assertEquals(1, pools.harbors().get("WOOD"));
    assertThrows(UnsupportedOperationException.class, () -> pools.terrains().put("HILLS", 1));
  }
}
