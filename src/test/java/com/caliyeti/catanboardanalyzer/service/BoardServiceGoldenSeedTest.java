package com.caliyeti.catanboardanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.caliyeti.catanboardanalyzer.model.Board;
import com.caliyeti.catanboardanalyzer.model.BoardGenerationRestriction;
import com.caliyeti.catanboardanalyzer.model.BoardGenerationRestrictions;
import com.caliyeti.catanboardanalyzer.model.HarborType;
import com.caliyeti.catanboardanalyzer.model.Scenario;
import com.caliyeti.catanboardanalyzer.model.SeedResolver;
import com.caliyeti.catanboardanalyzer.model.Terrain;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Golden-seed regression tests pinning exact deterministic tile and harbor assignments produced by
 * {@link BoardService} and {@link SeedResolver}.
 *
 * <p>Unlike same-run determinism checks ({@code assertEquals(first, second)}), these golden
 * snapshots detect unintended seed drift caused by changes to {@link ScenarioRegistry} topology or
 * harbor slot ordering, {@link SeedResolver} SHA-256 hashing, {@code ScenarioPool.shuffleTiles}, or
 * {@link BoardService#generateHarbors} ({@code HARBOR_SEED_SALT}). Assertions intentionally check
 * logical board content only (terrains, number tokens, and harbor path IDs—never pixel coordinates)
 * so they remain stable across client-side layout projection refactors ({@code #104}).
 *
 * <p><strong>Update policy:</strong> Golden snapshots in this class should <em>only</em> be
 * intentionally updated alongside an explicit, deliberate board generator change. Any unexpected
 * failure here signals accidental seed drift and must be investigated before changing expectations.
 */
class BoardServiceGoldenSeedTest {

  private static final long GOLDEN_NUMERIC_SEED = 42L;
  private static final String GOLDEN_NUMERIC_SEED_STRING = "42";
  private static final String GOLDEN_NAMED_SEED = "friday-night";
  private static final long GOLDEN_NAMED_SEED_HASH = -6866904521915294189L;

  private static final BoardGenerationRestrictions RECOMMENDED_HARBORS =
      BoardGenerationRestrictions.of(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT);

  private record TileAssignment(int tileId, Terrain terrain, Integer numberToken) {}

  private record HarborAssignment(int edgeId, HarborType type) {}

  private static final List<TileAssignment> CATAN_3_4_NUMERIC_42_TILES =
      List.of(
          tile(1, Terrain.DESERT, null),
          tile(2, Terrain.PASTURE, 4),
          tile(3, Terrain.PASTURE, 5),
          tile(4, Terrain.FIELDS, 3),
          tile(5, Terrain.FOREST, 8),
          tile(6, Terrain.PASTURE, 6),
          tile(7, Terrain.HILLS, 8),
          tile(8, Terrain.FIELDS, 5),
          tile(9, Terrain.HILLS, 12),
          tile(10, Terrain.MOUNTAINS, 9),
          tile(11, Terrain.FIELDS, 2),
          tile(12, Terrain.FOREST, 11),
          tile(13, Terrain.HILLS, 9),
          tile(14, Terrain.FIELDS, 4),
          tile(15, Terrain.MOUNTAINS, 6),
          tile(16, Terrain.MOUNTAINS, 10),
          tile(17, Terrain.FOREST, 10),
          tile(18, Terrain.FOREST, 11),
          tile(19, Terrain.PASTURE, 3));

  private static final List<HarborAssignment> CATAN_3_4_NUMERIC_42_HARBORS_NONE =
      List.of(
          harbor(5, HarborType.BRICK),
          harbor(6, HarborType.WHEAT),
          harbor(11, HarborType.GENERIC),
          harbor(12, HarborType.WOOD),
          harbor(35, HarborType.ORE),
          harbor(46, HarborType.SHEEP),
          harbor(49, HarborType.GENERIC),
          harbor(61, HarborType.GENERIC),
          harbor(68, HarborType.GENERIC));

  private static final List<HarborAssignment> CATAN_3_4_NUMERIC_42_HARBORS_RECOMMENDED =
      List.of(
          harbor(5, HarborType.SHEEP),
          harbor(11, HarborType.ORE),
          harbor(20, HarborType.WHEAT),
          harbor(31, HarborType.GENERIC),
          harbor(46, HarborType.GENERIC),
          harbor(53, HarborType.WOOD),
          harbor(61, HarborType.BRICK),
          harbor(65, HarborType.GENERIC),
          harbor(68, HarborType.GENERIC));

  private static final List<TileAssignment> CATAN_3_4_NAMED_TILES =
      List.of(
          tile(1, Terrain.PASTURE, 8),
          tile(2, Terrain.HILLS, 3),
          tile(3, Terrain.HILLS, 9),
          tile(4, Terrain.MOUNTAINS, 10),
          tile(5, Terrain.DESERT, null),
          tile(6, Terrain.FOREST, 10),
          tile(7, Terrain.FIELDS, 5),
          tile(8, Terrain.FOREST, 4),
          tile(9, Terrain.FOREST, 4),
          tile(10, Terrain.FOREST, 9),
          tile(11, Terrain.FIELDS, 3),
          tile(12, Terrain.PASTURE, 6),
          tile(13, Terrain.MOUNTAINS, 2),
          tile(14, Terrain.FIELDS, 6),
          tile(15, Terrain.PASTURE, 12),
          tile(16, Terrain.HILLS, 11),
          tile(17, Terrain.FIELDS, 8),
          tile(18, Terrain.MOUNTAINS, 5),
          tile(19, Terrain.PASTURE, 11));

  private static final List<HarborAssignment> CATAN_3_4_NAMED_HARBORS_NONE =
      List.of(
          harbor(12, HarborType.SHEEP),
          harbor(15, HarborType.WHEAT),
          harbor(31, HarborType.ORE),
          harbor(35, HarborType.GENERIC),
          harbor(36, HarborType.BRICK),
          harbor(46, HarborType.GENERIC),
          harbor(52, HarborType.GENERIC),
          harbor(61, HarborType.WOOD),
          harbor(69, HarborType.GENERIC));

  private static final List<HarborAssignment> CATAN_3_4_NAMED_HARBORS_RECOMMENDED =
      List.of(
          harbor(5, HarborType.GENERIC),
          harbor(11, HarborType.GENERIC),
          harbor(20, HarborType.SHEEP),
          harbor(31, HarborType.GENERIC),
          harbor(46, HarborType.ORE),
          harbor(53, HarborType.BRICK),
          harbor(61, HarborType.GENERIC),
          harbor(65, HarborType.WOOD),
          harbor(68, HarborType.WHEAT));

  private static final List<TileAssignment> CATAN_5_6_NUMERIC_42_TILES =
      List.of(
          tile(1, Terrain.HILLS, 3),
          tile(2, Terrain.PASTURE, 8),
          tile(3, Terrain.PASTURE, 6),
          tile(4, Terrain.FIELDS, 2),
          tile(5, Terrain.FOREST, 10),
          tile(6, Terrain.FOREST, 9),
          tile(7, Terrain.FIELDS, 5),
          tile(8, Terrain.FOREST, 9),
          tile(9, Terrain.FIELDS, 8),
          tile(10, Terrain.FIELDS, 11),
          tile(11, Terrain.DESERT, null),
          tile(12, Terrain.PASTURE, 9),
          tile(13, Terrain.PASTURE, 10),
          tile(14, Terrain.MOUNTAINS, 3),
          tile(15, Terrain.HILLS, 4),
          tile(16, Terrain.FOREST, 5),
          tile(17, Terrain.HILLS, 11),
          tile(18, Terrain.PASTURE, 4),
          tile(19, Terrain.FIELDS, 10),
          tile(20, Terrain.FOREST, 2),
          tile(21, Terrain.MOUNTAINS, 12),
          tile(22, Terrain.HILLS, 6),
          tile(23, Terrain.MOUNTAINS, 3),
          tile(24, Terrain.MOUNTAINS, 8),
          tile(25, Terrain.MOUNTAINS, 11),
          tile(26, Terrain.FOREST, 4),
          tile(27, Terrain.FIELDS, 5),
          tile(28, Terrain.DESERT, null),
          tile(29, Terrain.PASTURE, 6),
          tile(30, Terrain.HILLS, 12));

  private static final List<HarborAssignment> CATAN_5_6_NUMERIC_42_HARBORS_NONE =
      List.of(
          harbor(6, HarborType.WOOD),
          harbor(11, HarborType.GENERIC),
          harbor(12, HarborType.GENERIC),
          harbor(28, HarborType.WHEAT),
          harbor(31, HarborType.GENERIC),
          harbor(46, HarborType.GENERIC),
          harbor(49, HarborType.SHEEP),
          harbor(53, HarborType.ORE),
          harbor(67, HarborType.BRICK),
          harbor(108, HarborType.SHEEP),
          harbor(109, HarborType.GENERIC));

  private static final List<HarborAssignment> CATAN_5_6_NUMERIC_42_HARBORS_RECOMMENDED =
      List.of(
          harbor(5, HarborType.BRICK),
          harbor(11, HarborType.GENERIC),
          harbor(31, HarborType.SHEEP),
          harbor(35, HarborType.GENERIC),
          harbor(52, HarborType.WHEAT),
          harbor(67, HarborType.GENERIC),
          harbor(85, HarborType.GENERIC),
          harbor(90, HarborType.ORE),
          harbor(102, HarborType.WOOD),
          harbor(105, HarborType.GENERIC),
          harbor(107, HarborType.SHEEP));

  private static final List<TileAssignment> CATAN_5_6_NAMED_TILES =
      List.of(
          tile(1, Terrain.PASTURE, 6),
          tile(2, Terrain.FIELDS, 8),
          tile(3, Terrain.FOREST, 10),
          tile(4, Terrain.PASTURE, 12),
          tile(5, Terrain.DESERT, null),
          tile(6, Terrain.FIELDS, 6),
          tile(7, Terrain.FOREST, 4),
          tile(8, Terrain.PASTURE, 8),
          tile(9, Terrain.MOUNTAINS, 4),
          tile(10, Terrain.MOUNTAINS, 10),
          tile(11, Terrain.FIELDS, 2),
          tile(12, Terrain.PASTURE, 2),
          tile(13, Terrain.FOREST, 6),
          tile(14, Terrain.FOREST, 11),
          tile(15, Terrain.FIELDS, 3),
          tile(16, Terrain.HILLS, 9),
          tile(17, Terrain.FOREST, 5),
          tile(18, Terrain.FIELDS, 4),
          tile(19, Terrain.FOREST, 5),
          tile(20, Terrain.HILLS, 10),
          tile(21, Terrain.MOUNTAINS, 11),
          tile(22, Terrain.HILLS, 12),
          tile(23, Terrain.PASTURE, 3),
          tile(24, Terrain.MOUNTAINS, 9),
          tile(25, Terrain.MOUNTAINS, 9),
          tile(26, Terrain.DESERT, null),
          tile(27, Terrain.PASTURE, 3),
          tile(28, Terrain.HILLS, 8),
          tile(29, Terrain.FIELDS, 5),
          tile(30, Terrain.HILLS, 11));

  private static final List<HarborAssignment> CATAN_5_6_NAMED_HARBORS_NONE =
      List.of(
          harbor(28, HarborType.GENERIC),
          harbor(46, HarborType.BRICK),
          harbor(49, HarborType.GENERIC),
          harbor(54, HarborType.GENERIC),
          harbor(67, HarborType.ORE),
          harbor(68, HarborType.GENERIC),
          harbor(73, HarborType.GENERIC),
          harbor(84, HarborType.WHEAT),
          harbor(85, HarborType.WOOD),
          harbor(90, HarborType.SHEEP),
          harbor(105, HarborType.SHEEP));

  private static final List<HarborAssignment> CATAN_5_6_NAMED_HARBORS_RECOMMENDED =
      List.of(
          harbor(5, HarborType.GENERIC),
          harbor(11, HarborType.SHEEP),
          harbor(31, HarborType.BRICK),
          harbor(35, HarborType.ORE),
          harbor(52, HarborType.WHEAT),
          harbor(67, HarborType.GENERIC),
          harbor(85, HarborType.GENERIC),
          harbor(90, HarborType.GENERIC),
          harbor(102, HarborType.WOOD),
          harbor(105, HarborType.GENERIC),
          harbor(107, HarborType.SHEEP));

  private final ScenarioRegistry scenarioRegistry = new ScenarioRegistry();
  private final BoardService boardService = new BoardService(scenarioRegistry);

  @Test
  void seedResolverNamedSeedSha256MappingRemainsStable() {
    SeedResolver.ResolvedSeed resolved = SeedResolver.resolve(GOLDEN_NAMED_SEED);
    assertEquals(GOLDEN_NAMED_SEED, resolved.displaySeed());
    assertEquals(GOLDEN_NAMED_SEED_HASH, resolved.numericSeed());
    assertEquals(GOLDEN_NAMED_SEED_HASH, SeedResolver.toNumericSeed(GOLDEN_NAMED_SEED));
  }

  @Test
  void catan34NumericSeedMatchesGoldenSnapshots() {
    Board noneLong =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_3_4.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NUMERIC_SEED,
            BoardGenerationRestrictions.NONE);
    Board noneString =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_3_4.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NUMERIC_SEED_STRING,
            BoardGenerationRestrictions.NONE);
    assertEquals(noneLong, noneString);
    assertGoldenAssignments(
        noneLong,
        GOLDEN_NUMERIC_SEED_STRING,
        CATAN_3_4_NUMERIC_42_TILES,
        CATAN_3_4_NUMERIC_42_HARBORS_NONE);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_3_4,
        BoardGenerationRestrictions.NONE,
        GOLDEN_NUMERIC_SEED,
        CATAN_3_4_NUMERIC_42_HARBORS_NONE);

    Board recommended =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_3_4.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NUMERIC_SEED,
            RECOMMENDED_HARBORS);
    assertGoldenAssignments(
        recommended,
        GOLDEN_NUMERIC_SEED_STRING,
        CATAN_3_4_NUMERIC_42_TILES,
        CATAN_3_4_NUMERIC_42_HARBORS_RECOMMENDED);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_3_4,
        RECOMMENDED_HARBORS,
        GOLDEN_NUMERIC_SEED,
        CATAN_3_4_NUMERIC_42_HARBORS_RECOMMENDED);
  }

  @Test
  void catan34NamedSeedMatchesGoldenSnapshots() {
    Board none =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_3_4.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NAMED_SEED,
            BoardGenerationRestrictions.NONE);
    assertGoldenAssignments(
        none, GOLDEN_NAMED_SEED, CATAN_3_4_NAMED_TILES, CATAN_3_4_NAMED_HARBORS_NONE);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_3_4,
        BoardGenerationRestrictions.NONE,
        GOLDEN_NAMED_SEED_HASH,
        CATAN_3_4_NAMED_HARBORS_NONE);

    Board recommended =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_3_4.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NAMED_SEED,
            RECOMMENDED_HARBORS);
    assertGoldenAssignments(
        recommended,
        GOLDEN_NAMED_SEED,
        CATAN_3_4_NAMED_TILES,
        CATAN_3_4_NAMED_HARBORS_RECOMMENDED);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_3_4,
        RECOMMENDED_HARBORS,
        GOLDEN_NAMED_SEED_HASH,
        CATAN_3_4_NAMED_HARBORS_RECOMMENDED);
  }

  @Test
  void catan56NumericSeedMatchesGoldenSnapshots() {
    Board noneLong =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_5_6.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NUMERIC_SEED,
            BoardGenerationRestrictions.NONE);
    Board noneString =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_5_6.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NUMERIC_SEED_STRING,
            BoardGenerationRestrictions.NONE);
    assertEquals(noneLong, noneString);
    assertGoldenAssignments(
        noneLong,
        GOLDEN_NUMERIC_SEED_STRING,
        CATAN_5_6_NUMERIC_42_TILES,
        CATAN_5_6_NUMERIC_42_HARBORS_NONE);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_5_6,
        BoardGenerationRestrictions.NONE,
        GOLDEN_NUMERIC_SEED,
        CATAN_5_6_NUMERIC_42_HARBORS_NONE);

    Board recommended =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_5_6.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NUMERIC_SEED,
            RECOMMENDED_HARBORS);
    assertGoldenAssignments(
        recommended,
        GOLDEN_NUMERIC_SEED_STRING,
        CATAN_5_6_NUMERIC_42_TILES,
        CATAN_5_6_NUMERIC_42_HARBORS_RECOMMENDED);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_5_6,
        RECOMMENDED_HARBORS,
        GOLDEN_NUMERIC_SEED,
        CATAN_5_6_NUMERIC_42_HARBORS_RECOMMENDED);
  }

  @Test
  void catan56NamedSeedMatchesGoldenSnapshots() {
    Board none =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_5_6.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NAMED_SEED,
            BoardGenerationRestrictions.NONE);
    assertGoldenAssignments(
        none, GOLDEN_NAMED_SEED, CATAN_5_6_NAMED_TILES, CATAN_5_6_NAMED_HARBORS_NONE);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_5_6,
        BoardGenerationRestrictions.NONE,
        GOLDEN_NAMED_SEED_HASH,
        CATAN_5_6_NAMED_HARBORS_NONE);

    Board recommended =
        boardService.generateBoard(
            "pointy",
            Scenario.CATAN_5_6.key(),
            38.0,
            800.0,
            600.0,
            GOLDEN_NAMED_SEED,
            RECOMMENDED_HARBORS);
    assertGoldenAssignments(
        recommended,
        GOLDEN_NAMED_SEED,
        CATAN_5_6_NAMED_TILES,
        CATAN_5_6_NAMED_HARBORS_RECOMMENDED);
    assertGoldenGenerateHarbors(
        Scenario.CATAN_5_6,
        RECOMMENDED_HARBORS,
        GOLDEN_NAMED_SEED_HASH,
        CATAN_5_6_NAMED_HARBORS_RECOMMENDED);
  }

  @ParameterizedTest
  @CsvSource({
    "catan-3-4, 42, false",
    "catan-3-4, 42, true",
    "catan-3-4, friday-night, false",
    "catan-3-4, friday-night, true",
    "catan-5-6, 42, false",
    "catan-5-6, 42, true",
    "catan-5-6, friday-night, false",
    "catan-5-6, friday-night, true"
  })
  void pointyAndFlatOrientationsProduceIdenticalLogicalAssignments(
      String scenarioKey, String seed, boolean useRecommendedHarbors) {
    BoardGenerationRestrictions restrictions =
        useRecommendedHarbors ? RECOMMENDED_HARBORS : BoardGenerationRestrictions.NONE;

    Board pointy =
        boardService.generateBoard("pointy", scenarioKey, 38.0, 800.0, 600.0, seed, restrictions);
    Board flat =
        boardService.generateBoard("flat", scenarioKey, 45.0, 1024.0, 768.0, seed, restrictions);

    assertEquals(pointy.seed(), flat.seed());
    assertEquals(extractTileAssignments(pointy), extractTileAssignments(flat));
    assertEquals(extractHarborAssignments(pointy), extractHarborAssignments(flat));
    assertEquals(extractPathHarborAssignments(pointy), extractPathHarborAssignments(flat));
    assertEquals(pointy.harbors(), flat.harbors());
  }

  private void assertGoldenAssignments(
      Board board,
      String expectedSeed,
      List<TileAssignment> expectedTiles,
      List<HarborAssignment> expectedHarbors) {
    assertEquals(expectedSeed, board.seed());
    assertEquals(expectedTiles, extractTileAssignments(board));
    assertEquals(expectedHarbors, extractHarborAssignments(board));
    assertEquals(expectedHarbors, extractPathHarborAssignments(board));
  }

  private void assertGoldenGenerateHarbors(
      Scenario scenario,
      BoardGenerationRestrictions restrictions,
      long numericSeed,
      List<HarborAssignment> expectedHarbors) {
    Map<Integer, HarborType> actual =
        boardService.generateHarbors(scenario, restrictions, numericSeed).entrySet().stream()
            .collect(
                Collectors.toMap(
                    Map.Entry::getKey, entry -> HarborType.valueOf(entry.getValue().name())));
    Map<Integer, HarborType> expected =
        expectedHarbors.stream()
            .collect(Collectors.toMap(HarborAssignment::edgeId, HarborAssignment::type));
    assertEquals(expected, actual);
  }

  private static List<TileAssignment> extractTileAssignments(Board board) {
    return board.hexTiles().stream()
        .map(tile -> tile(tile.id(), tile.terrain(), tile.numberToken()))
        .toList();
  }

  private static List<HarborAssignment> extractHarborAssignments(Board board) {
    return board.harbors().stream()
        .map(harbor -> harbor(harbor.edgeId(), harbor.type()))
        .toList();
  }

  private static List<HarborAssignment> extractPathHarborAssignments(Board board) {
    return board.paths().stream()
        .filter(path -> path.harbor() != null)
        .map(path -> harbor(path.id(), path.harbor().type()))
        .toList();
  }

  private static TileAssignment tile(int tileId, Terrain terrain, Integer numberToken) {
    return new TileAssignment(tileId, terrain, numberToken);
  }

  private static HarborAssignment harbor(int edgeId, HarborType type) {
    return new HarborAssignment(edgeId, type);
  }
}
