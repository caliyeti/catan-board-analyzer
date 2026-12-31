package com.caliyeti.catanboardanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.caliyeti.catanboardanalyzer.model.Board;
import com.caliyeti.catanboardanalyzer.model.Harbor;
import com.caliyeti.catanboardanalyzer.model.HexTile;
import com.caliyeti.catanboardanalyzer.model.Path;
import com.caliyeti.catanboardanalyzer.model.PathType;
import com.caliyeti.catanboardanalyzer.model.Terrain;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BoardServiceTest {

  private final BoardService boardService = new BoardService(new ScenarioRegistry());

  @ParameterizedTest
  @CsvSource({
    "pointy, catan-3-4, 19, 54, 72, 9",
    "flat, catan-3-4, 19, 54, 72, 9",
    "pointy, catan-5-6, 30, 80, 109, 11",
    "flat, catan-5-6, 30, 80, 109, 11"
  })
  void generateBoardAssemblesValidAndDeterministicBoards(
      String orientation,
      String scenarioKey,
      int expectedHexes,
      int expectedIntersections,
      int expectedPaths,
      int expectedHarbors) {
    long seed = 424242L;
    Board first = boardService.generateBoard(orientation, scenarioKey, 38.0, 800.0, 600.0, seed);
    Board second = boardService.generateBoard(orientation, scenarioKey, 38.0, 800.0, 600.0, seed);

    assertEquals(first, second);
    assertEquals(orientation, first.orientation());
    assertEquals(scenarioKey, first.scenario());
    assertEquals(Long.toString(seed), first.seed());
    assertEquals(expectedHexes, first.hexTiles().size());
    assertEquals(expectedIntersections, first.intersections().size());
    assertEquals(expectedPaths, first.paths().size());
    assertEquals(expectedHarbors, first.harbors().size());

    // Desert tiles have null number tokens; producing tiles have valid 2..12 tokens (excluding 7)
    for (HexTile tile : first.hexTiles()) {
      assertEquals(6, tile.intersectionIds().size());
      if (tile.terrain() == Terrain.DESERT) {
        assertNull(tile.numberToken());
      } else {
        assertNotNull(tile.numberToken());
        int token = tile.numberToken();
        assertTrue(token >= 2 && token <= 12 && token != 7);
      }
    }

    // Every harbor attaches to a COASTAL path and matches the path's endpoints and harbor link
    Map<Integer, Path> pathById =
        first.paths().stream().collect(Collectors.toMap(Path::id, Function.identity()));
    for (Harbor harbor : first.harbors()) {
      Path edge = pathById.get(harbor.edgeId());
      assertNotNull(edge);
      assertEquals(PathType.COASTAL, edge.type());
      assertEquals(harbor, edge.harbor());
      assertEquals(
          List.of(edge.startIntersectionId(), edge.endIntersectionId()), harbor.intersectionIds());
    }

    // Number of paths carrying a harbor equals total harbor count
    long pathsWithHarbors = first.paths().stream().filter(p -> p.harbor() != null).count();
    assertEquals(expectedHarbors, pathsWithHarbors);

    // Expected scenario pools match the freshly generated board's actual counts with zero drift
    assertNotNull(first.expectedPools());
    Map<String, Integer> actualTerrains =
        first.hexTiles().stream()
            .collect(
                Collectors.groupingBy(
                    t -> t.terrain().name(), Collectors.summingInt(t -> 1)));
    Map<Integer, Integer> actualTokens =
        first.hexTiles().stream()
            .filter(t -> t.numberToken() != null)
            .collect(Collectors.groupingBy(HexTile::numberToken, Collectors.summingInt(t -> 1)));
    Map<String, Integer> actualHarbors =
        first.harbors().stream()
            .collect(
                Collectors.groupingBy(
                    h -> h.type().name(), Collectors.summingInt(h -> 1)));

    assertEquals(first.expectedPools().terrains(), actualTerrains);
    assertEquals(first.expectedPools().numberTokens(), actualTokens);
    assertEquals(first.expectedPools().harbors(), actualHarbors);
  }

  @Test
  void generateBoardThrowsForUnsupportedScenario() {
    assertThrows(
        IllegalArgumentException.class,
        () -> boardService.generateBoard("pointy", "unknown-scenario", 38.0, 600.0, 600.0, 1L));
  }

  @Test
  void generateBoardSupportsNamedStringSeedsAndMatchesNumericLongOverload() {
    Board numericLong = boardService.generateBoard("pointy", "catan-3-4", 38.0, 800.0, 600.0, 777L);
    Board numericString =
        boardService.generateBoard("pointy", "catan-3-4", 38.0, 800.0, 600.0, "777");
    assertEquals(numericLong, numericString);
    assertEquals("777", numericString.seed());

    Board namedFirst =
        boardService.generateBoard("pointy", "catan-3-4", 38.0, 800.0, 600.0, "  friday-night  ");
    Board namedSecond =
        boardService.generateBoard("pointy", "catan-3-4", 38.0, 800.0, 600.0, "friday-night");
    assertEquals(namedFirst, namedSecond);
    assertEquals("friday-night", namedFirst.seed());
  }
}
