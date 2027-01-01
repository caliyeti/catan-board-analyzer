package com.caliyeti.catanboardanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.caliyeti.catanboardanalyzer.model.Board;
import com.caliyeti.catanboardanalyzer.model.BoardGenerationRestriction;
import com.caliyeti.catanboardanalyzer.model.BoardGenerationRestrictions;
import com.caliyeti.catanboardanalyzer.model.Harbor;
import com.caliyeti.catanboardanalyzer.model.HexTile;
import com.caliyeti.catanboardanalyzer.model.Path;
import com.caliyeti.catanboardanalyzer.model.PathType;
import com.caliyeti.catanboardanalyzer.model.Scenario;
import com.caliyeti.catanboardanalyzer.model.Terrain;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BoardServiceTest {

  private final ScenarioRegistry scenarioRegistry = new ScenarioRegistry();
  private final BoardService boardService = new BoardService(scenarioRegistry);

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

  @ParameterizedTest
  @CsvSource({"catan-3-4, 9", "catan-5-6, 11"})
  void generateBoardRespectsRecommendedHarborPlacementAndDeterminism(
      String scenarioKey, int expectedHarbors) {
    Scenario scenario = Scenario.fromKey(scenarioKey);
    Set<Integer> recommendedSlots =
        Set.copyOf(scenarioRegistry.getRecommendedHarborSlotPathIds(scenario));
    BoardGenerationRestrictions recommendedRestrictions =
        BoardGenerationRestrictions.of(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT);

    for (long seed : List.of(1L, 42L, 777L, 99999L)) {
      Board recommendedFirst =
          boardService.generateBoard(
              "pointy", scenarioKey, 38.0, 800.0, 600.0, seed, recommendedRestrictions);
      Board recommendedSecond =
          boardService.generateBoard(
              "pointy",
              scenarioKey,
              38.0,
              800.0,
              600.0,
              Long.toString(seed),
              recommendedRestrictions);
      assertEquals(recommendedFirst, recommendedSecond);
      assertEquals(expectedHarbors, recommendedFirst.harbors().size());

      Set<Integer> placedEdges =
          recommendedFirst.harbors().stream().map(Harbor::edgeId).collect(Collectors.toSet());
      assertEquals(recommendedSlots, placedEdges);

      Set<Integer> usedIntersections = new HashSet<>();
      for (Harbor harbor : recommendedFirst.harbors()) {
        for (int intersectionId : harbor.intersectionIds()) {
          assertTrue(
              usedIntersections.add(intersectionId),
              "Recommended harbors must not share intersection " + intersectionId);
        }
      }

      // NONE / null restrictions match the backward-compatible 6-arg overload and preserve
      // identical terrains and number tokens for the same seed
      Board unconstrained =
          boardService.generateBoard(
              "pointy", scenarioKey, 38.0, 800.0, 600.0, seed, BoardGenerationRestrictions.NONE);
      Board nullRestrictions =
          boardService.generateBoard(
              "pointy", scenarioKey, 38.0, 800.0, 600.0, seed, (BoardGenerationRestrictions) null);
      Board defaultOverload =
          boardService.generateBoard("pointy", scenarioKey, 38.0, 800.0, 600.0, seed);
      assertEquals(defaultOverload, unconstrained);
      assertEquals(defaultOverload, nullRestrictions);
      assertEquals(recommendedFirst.hexTiles(), unconstrained.hexTiles());
    }

    // Across seeds, unconstrained placement uses coastal slots outside the recommended set
    boolean placedOutsideRecommended = false;
    for (long seed = 1L; seed <= 25L; seed++) {
      Board unconstrained =
          boardService.generateBoard(
              "pointy", scenarioKey, 38.0, 800.0, 600.0, seed, BoardGenerationRestrictions.NONE);
      if (unconstrained.harbors().stream().anyMatch(h -> !recommendedSlots.contains(h.edgeId()))) {
        placedOutsideRecommended = true;
        break;
      }
    }
    assertTrue(
        placedOutsideRecommended,
        "Unconstrained harbor placement should place harbors across all coastal edges");
  }

  @ParameterizedTest
  @CsvSource({"catan-3-4, 9", "catan-5-6, 11"})
  void generateHarborsIsDeterministicPerScenarioRestrictionsAndSeed(
      String scenarioKey, int expectedHarbors) {
    Scenario scenario = Scenario.fromKey(scenarioKey);
    BoardGenerationRestrictions recommended =
        BoardGenerationRestrictions.of(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT);

    var first = boardService.generateHarbors(scenario, recommended, 12345L);
    var second = boardService.generateHarbors(scenario, recommended, 12345L);
    assertEquals(first, second);
    assertEquals(expectedHarbors, first.size());
    assertEquals(
        Set.copyOf(scenarioRegistry.getRecommendedHarborSlotPathIds(scenario)), first.keySet());

    var unrestrictedNone =
        boardService.generateHarbors(scenario, BoardGenerationRestrictions.NONE, 12345L);
    var unrestrictedNull = boardService.generateHarbors(scenario, null, 12345L);
    assertEquals(unrestrictedNone, unrestrictedNull);
    assertEquals(expectedHarbors, unrestrictedNone.size());
    assertTrue(
        Set.copyOf(scenarioRegistry.getHarborSlotPathIds(scenario))
            .containsAll(unrestrictedNone.keySet()));

    // BoardService.generateBoard uses the exact same harbor placements as generateHarbors
    Board board = boardService.generateBoard("pointy", scenarioKey, 38.0, 800.0, 600.0, 12345L, recommended);
    Map<Integer, String> boardHarbors =
        board.harbors().stream()
            .collect(Collectors.toMap(Harbor::edgeId, h -> h.type().name()));
    Map<Integer, String> expectedHarborMap =
        first.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().name()));
    assertEquals(expectedHarborMap, boardHarbors);
  }
}
