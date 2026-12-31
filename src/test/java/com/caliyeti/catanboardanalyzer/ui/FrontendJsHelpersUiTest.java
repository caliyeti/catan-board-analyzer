package com.caliyeti.catanboardanalyzer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Verifies pure frontend ES module helpers (geometry, hit-testing math, token clearing, CSS theme
 * token loading, and board-state lookups) in a real Chromium engine via dynamic {@code import()}.
 */
class FrontendJsHelpersUiTest extends AbstractPlaywrightUiTest {

  private static final double EPSILON = 1e-6;

  @Test
  @SuppressWarnings("unchecked")
  void calculateAutoRadiusHandlesOrientationsScenariosAndMinimumClamp() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { PADDING, calculateAutoRadius } = await import('/js/geometry.js');"
                    + " return {"
                    + "   padding: PADDING,"
                    + "   pointy34: calculateAutoRadius(1000, 800, 'pointy', 'catan-3-4'),"
                    + "   flat34: calculateAutoRadius(1000, 800, 'flat', 'catan-3-4'),"
                    + "   pointy56: calculateAutoRadius(1000, 800, 'pointy', 'catan-5-6'),"
                    + "   flat56: calculateAutoRadius(1000, 800, 'flat', 'catan-5-6'),"
                    + "   numeric30: calculateAutoRadius(1000, 800, 'pointy', 30),"
                    + "   widePointy: calculateAutoRadius(1400, 600, 'pointy', 'catan-3-4'),"
                    + "   wideFlat: calculateAutoRadius(1400, 600, 'flat', 'catan-3-4'),"
                    + "   tinyClamped: calculateAutoRadius(60, 60, 'pointy', 'catan-5-6')"
                    + " };"
                    + "}");

    assertEquals(24, ((Number) result.get("padding")).intValue());

    double sqrt3 = Math.sqrt(3.0);
    double availW = 1000.0 - 48.0;
    double availH = 800.0 - 48.0;

    double expectedPointy34 = Math.min(availW / (6.2 * sqrt3), availH / 9.5);
    double expectedFlat34 = Math.min(availW / 9.5, availH / (6.2 * sqrt3));
    double expectedPointy56 = Math.min(availW / (7.2 * sqrt3), availH / 12.5);
    double expectedFlat56 = Math.min(availW / 12.5, availH / (7.2 * sqrt3));

    double pointy34 = ((Number) result.get("pointy34")).doubleValue();
    double flat34 = ((Number) result.get("flat34")).doubleValue();
    double pointy56 = ((Number) result.get("pointy56")).doubleValue();
    double flat56 = ((Number) result.get("flat56")).doubleValue();
    double numeric30 = ((Number) result.get("numeric30")).doubleValue();

    assertEquals(expectedPointy34, pointy34, EPSILON);
    assertEquals(expectedFlat34, flat34, EPSILON);
    assertEquals(expectedPointy56, pointy56, EPSILON);
    assertEquals(expectedFlat56, flat56, EPSILON);
    assertEquals(pointy56, numeric30, EPSILON);

    assertTrue(pointy56 < pointy34, "5-6 player board should yield a smaller radius than 3-4");
    assertTrue(flat56 < flat34, "5-6 player flat board should yield a smaller radius than 3-4");

    double widePointy = ((Number) result.get("widePointy")).doubleValue();
    double wideFlat = ((Number) result.get("wideFlat")).doubleValue();
    assertTrue(
        widePointy > wideFlat,
        "On a wide height-constrained viewport, pointy-top fits a larger radius than flat-top");

    double tinyClamped = ((Number) result.get("tinyClamped")).doubleValue();
    assertEquals(10.0, tinyClamped, EPSILON);
  }

  @Test
  @SuppressWarnings("unchecked")
  void resolveBestFitOrientationMaximizesHexRadiusAndHandlesTiesAndExplicitOverrides() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { resolveBestFitOrientation, resolveOrientation } ="
                    + "   await import('/js/geometry.js');"
                    + " return {"
                    + "   landscape34: resolveBestFitOrientation(1200, 700, 'catan-3-4'),"
                    + "   portrait34: resolveBestFitOrientation(400, 900, 'catan-3-4'),"
                    + "   squareTie34: resolveBestFitOrientation(600, 600, 'catan-3-4'),"
                    + "   landscape56: resolveBestFitOrientation(1200, 700, 'catan-5-6'),"
                    + "   portrait56: resolveBestFitOrientation(400, 900, 'catan-5-6'),"
                    + "   squareTie56: resolveBestFitOrientation(600, 600, 'catan-5-6'),"
                    + "   bestFitOption: resolveOrientation('best-fit', 400, 900, 'catan-3-4'),"
                    + "   autoOption: resolveOrientation('auto', 400, 900, 'catan-3-4'),"
                    + "   explicitFlat: resolveOrientation('flat', 1200, 700, 'catan-3-4'),"
                    + "   explicitPointy: resolveOrientation('pointy', 400, 900, 'catan-3-4')"
                    + " };"
                    + "}");

    assertEquals("pointy", result.get("landscape34"));
    assertEquals("flat", result.get("portrait34"));
    assertEquals("pointy", result.get("squareTie34"));
    assertEquals("flat", result.get("landscape56"));
    assertEquals("pointy", result.get("portrait56"));
    assertEquals("pointy", result.get("squareTie56"));
    assertEquals("flat", result.get("bestFitOption"));
    assertEquals("flat", result.get("autoOption"));
    assertEquals("flat", result.get("explicitFlat"));
    assertEquals("pointy", result.get("explicitPointy"));
  }

  @Test
  @SuppressWarnings("unchecked")
  void isPointInPolygonClassifiesInsideOutsideAndInvalidPolygons() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { isPointInPolygon } = await import('/js/geometry.js');"
                    + " const square = [{x:0,y:0}, {x:10,y:0}, {x:10,y:10}, {x:0,y:10}];"
                    + " const hex = Array.from({length: 6}, (_, i) => {"
                    + "   const a = (Math.PI / 3) * i - Math.PI / 6;"
                    + "   return { x: 100 + 50 * Math.cos(a), y: 100 + 50 * Math.sin(a) };"
                    + " });"
                    + " return {"
                    + "   squareInside: isPointInPolygon(5, 5, square),"
                    + "   squareOutsideRight: isPointInPolygon(15, 5, square),"
                    + "   squareOutsideLeft: isPointInPolygon(-1, 5, square),"
                    + "   hexCenter: isPointInPolygon(100, 100, hex),"
                    + "   hexInnerOffset: isPointInPolygon(125, 100, hex),"
                    + "   hexOutside: isPointInPolygon(160, 100, hex),"
                    + "   nullPoly: isPointInPolygon(5, 5, null),"
                    + "   emptyPoly: isPointInPolygon(5, 5, []),"
                    + "   twoPoints: isPointInPolygon(5, 5, [{x:0,y:0}, {x:10,y:10}])"
                    + " };"
                    + "}");

    assertEquals(Boolean.TRUE, result.get("squareInside"));
    assertEquals(Boolean.FALSE, result.get("squareOutsideRight"));
    assertEquals(Boolean.FALSE, result.get("squareOutsideLeft"));
    assertEquals(Boolean.TRUE, result.get("hexCenter"));
    assertEquals(Boolean.TRUE, result.get("hexInnerOffset"));
    assertEquals(Boolean.FALSE, result.get("hexOutside"));
    assertEquals(Boolean.FALSE, result.get("nullPoly"));
    assertEquals(Boolean.FALSE, result.get("emptyPoly"));
    assertEquals(Boolean.FALSE, result.get("twoPoints"));
  }

  @Test
  @SuppressWarnings("unchecked")
  void pointToSegmentDistanceHandlesInteriorEndpointsAndZeroLengthSegments() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { pointToSegmentDistance } = await import('/js/geometry.js');"
                    + " return {"
                    + "   onSegment: pointToSegmentDistance(5, 0, 0, 0, 10, 0),"
                    + "   perpendicular: pointToSegmentDistance(5, 4, 0, 0, 10, 0),"
                    + "   pastStart: pointToSegmentDistance(-3, 4, 0, 0, 10, 0),"
                    + "   pastEnd: pointToSegmentDistance(13, 4, 0, 0, 10, 0),"
                    + "   zeroLength: pointToSegmentDistance(5, 7, 2, 3, 2, 3)"
                    + " };"
                    + "}");

    assertEquals(0.0, ((Number) result.get("onSegment")).doubleValue(), EPSILON);
    assertEquals(4.0, ((Number) result.get("perpendicular")).doubleValue(), EPSILON);
    assertEquals(5.0, ((Number) result.get("pastStart")).doubleValue(), EPSILON);
    assertEquals(5.0, ((Number) result.get("pastEnd")).doubleValue(), EPSILON);
    assertEquals(5.0, ((Number) result.get("zeroLength")).doubleValue(), EPSILON);
  }

  @Test
  @SuppressWarnings("unchecked")
  void getHarborPolygonBuildsOutwardFacingPentagonWithInteriorCenter() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { getHarborPolygon, isPointInPolygon } ="
                    + "   await import('/js/geometry.js');"
                    + " const v1 = { x: 100, y: 50 };"
                    + " const v2 = { x: 150, y: 50 };"
                    + " const boardCenter = { x: 125, y: 150 };"
                    + " const poly = getHarborPolygon(v1, v2, 0, -1, 40, boardCenter);"
                    + " const flipped = getHarborPolygon(v1, v2, 0, 1, 40, boardCenter);"
                    + " const zeroNormal = getHarborPolygon(v1, v2, 0, 0, 40, boardCenter);"
                    + " return {"
                    + "   pointCount: poly.points.length,"
                    + "   gap: poly.gap,"
                    + "   ox: poly.ox,"
                    + "   oy: poly.oy,"
                    + "   tx: poly.tx,"
                    + "   ty: poly.ty,"
                    + "   baseWidth: poly.baseWidth,"
                    + "   height: poly.height,"
                    + "   centerInside: isPointInPolygon("
                    + "     poly.center.x, poly.center.y, poly.points),"
                    + "   flippedOy: flipped.oy,"
                    + "   zeroNormalOy: zeroNormal.oy"
                    + " };"
                    + "}");

    assertEquals(5, ((Number) result.get("pointCount")).intValue());
    assertEquals(4.8, ((Number) result.get("gap")).doubleValue(), EPSILON);
    assertEquals(0.0, ((Number) result.get("ox")).doubleValue(), EPSILON);
    assertEquals(-1.0, ((Number) result.get("oy")).doubleValue(), EPSILON);
    assertEquals(1.0, ((Number) result.get("tx")).doubleValue(), EPSILON);
    assertEquals(0.0, ((Number) result.get("ty")).doubleValue(), EPSILON);

    double expectedBaseWidth = Math.min(50.0 * 0.78, 40.0 * 0.92);
    double expectedHeight = 3.0 * Math.sqrt(3.0) * (expectedBaseWidth / 10.0);
    assertEquals(expectedBaseWidth, ((Number) result.get("baseWidth")).doubleValue(), EPSILON);
    assertEquals(expectedHeight, ((Number) result.get("height")).doubleValue(), EPSILON);
    assertEquals(Boolean.TRUE, result.get("centerInside"));
    assertEquals(-1.0, ((Number) result.get("flippedOy")).doubleValue(), EPSILON);
    assertEquals(-1.0, ((Number) result.get("zeroNormalOy")).doubleValue(), EPSILON);
  }

  @Test
  @SuppressWarnings("unchecked")
  void isClearTokenValueRecognizesClearTokensAndRejectsNumericTokens() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { isClearTokenValue } = await import('/js/ui.js');"
                    + " return {"
                    + "   empty: isClearTokenValue(''),"
                    + "   clearLower: isClearTokenValue('clear'),"
                    + "   clearUpperPadded: isClearTokenValue('  CLEAR  '),"
                    + "   noneValue: isClearTokenValue('none'),"
                    + "   nullString: isClearTokenValue('NULL'),"
                    + "   nullValue: isClearTokenValue(null),"
                    + "   undefinedValue: isClearTokenValue(undefined),"
                    + "   two: isClearTokenValue('2'),"
                    + "   six: isClearTokenValue('6'),"
                    + "   eight: isClearTokenValue('8'),"
                    + "   twelve: isClearTokenValue('12'),"
                    + "   zero: isClearTokenValue('0')"
                    + " };"
                    + "}");

    assertEquals(Boolean.TRUE, result.get("empty"));
    assertEquals(Boolean.TRUE, result.get("clearLower"));
    assertEquals(Boolean.TRUE, result.get("clearUpperPadded"));
    assertEquals(Boolean.TRUE, result.get("noneValue"));
    assertEquals(Boolean.TRUE, result.get("nullString"));
    assertEquals(Boolean.TRUE, result.get("nullValue"));
    assertEquals(Boolean.TRUE, result.get("undefinedValue"));

    assertEquals(Boolean.FALSE, result.get("two"));
    assertEquals(Boolean.FALSE, result.get("six"));
    assertEquals(Boolean.FALSE, result.get("eight"));
    assertEquals(Boolean.FALSE, result.get("twelve"));
    assertEquals(Boolean.FALSE, result.get("zero"));
  }

  @Test
  @SuppressWarnings("unchecked")
  void parseSeedInputAndGenerateRandomSeedHandleTextNumericAndMaxLength() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { MAX_SEED_LENGTH, parseSeedInput, generateRandomSeed } ="
                    + "   await import('/js/ui.js');"
                    + " const fixedNow = String(Date.now());"
                    + " return {"
                    + "   maxLen: MAX_SEED_LENGTH,"
                    + "   blank: parseSeedInput('   '),"
                    + "   positive: parseSeedInput('42'),"
                    + "   negative: parseSeedInput('-99'),"
                    + "   maxLong: parseSeedInput('9223372036854775807'),"
                    + "   namedText: parseSeedInput('  friday night #1  '),"
                    + "   exactMax: parseSeedInput('a'.repeat(MAX_SEED_LENGTH)),"
                    + "   tooLong: parseSeedInput('a'.repeat(MAX_SEED_LENGTH + 1)),"
                    + "   nextDistinct: generateRandomSeed(fixedNow) !== fixedNow"
                    + " };"
                    + "}");

    assertEquals(128, ((Number) result.get("maxLen")).intValue());

    Map<String, Object> blank = (Map<String, Object>) result.get("blank");
    assertEquals(Boolean.TRUE, blank.get("valid"));
    assertEquals(null, blank.get("seed"));

    Map<String, Object> positive = (Map<String, Object>) result.get("positive");
    assertEquals(Boolean.TRUE, positive.get("valid"));
    assertEquals("42", positive.get("seed"));

    Map<String, Object> negative = (Map<String, Object>) result.get("negative");
    assertEquals(Boolean.TRUE, negative.get("valid"));
    assertEquals("-99", negative.get("seed"));

    Map<String, Object> maxLong = (Map<String, Object>) result.get("maxLong");
    assertEquals(Boolean.TRUE, maxLong.get("valid"));
    assertEquals("9223372036854775807", maxLong.get("seed"));

    Map<String, Object> namedText = (Map<String, Object>) result.get("namedText");
    assertEquals(Boolean.TRUE, namedText.get("valid"));
    assertEquals("friday night #1", namedText.get("seed"));

    Map<String, Object> exactMax = (Map<String, Object>) result.get("exactMax");
    assertEquals(Boolean.TRUE, exactMax.get("valid"));
    assertEquals("a".repeat(128), exactMax.get("seed"));

    Map<String, Object> tooLong = (Map<String, Object>) result.get("tooLong");
    assertEquals(Boolean.FALSE, tooLong.get("valid"));
    assertFalse(String.valueOf(tooLong.get("error")).isBlank());

    assertEquals(Boolean.TRUE, result.get("nextDistinct"));
  }

  @Test
  @SuppressWarnings("unchecked")
  void getModifyBoardVisibilityResolvesContextAwarePalettesForEverySelectionType() {
    openApp();

    Map<String, Map<String, Object>> result =
        (Map<String, Map<String, Object>>)
            page.evaluate(
                "async () => {"
                    + " const { getModifyBoardVisibility } = await import('/js/ui.js');"
                    + " return {"
                    + "   none: getModifyBoardVisibility({}),"
                    + "   forestHex: getModifyBoardVisibility({ hexTile: { id: 1, terrain: 'FOREST' } }),"
                    + "   desertHex: getModifyBoardVisibility({ hexTile: { id: 2, terrain: 'DESERT' } }),"
                    + "   seaHex: getModifyBoardVisibility({ hexTile: { id: 3, terrain: 'SEA' } }),"
                    + "   harbor: getModifyBoardVisibility({ harbor: { id: 1, type: 'WOOD' } }),"
                    + "   coastalWithHarbor: getModifyBoardVisibility({ path: { id: 1, type: 'COASTAL', harbor: { id: 1 } } }),"
                    + "   coastalNoHarbor: getModifyBoardVisibility({ path: { id: 9999, type: 'COASTAL', harbor: null } }),"
                    + "   inlandPath: getModifyBoardVisibility({ path: { id: 2, type: 'INLAND' } }),"
                    + "   intersection: getModifyBoardVisibility({ intersection: { id: 1 } })"
                    + " };"
                    + "}");

    assertEquals(Boolean.FALSE, result.get("none").get("openBoard"));
    assertEquals(Boolean.FALSE, result.get("none").get("showTerrain"));
    assertEquals(Boolean.FALSE, result.get("none").get("showToken"));
    assertEquals(Boolean.FALSE, result.get("none").get("showHarbor"));
    assertNotNull(result.get("none").get("hint"));

    assertEquals(Boolean.TRUE, result.get("forestHex").get("openBoard"));
    assertEquals(Boolean.TRUE, result.get("forestHex").get("showTerrain"));
    assertEquals(Boolean.TRUE, result.get("forestHex").get("showToken"));
    assertEquals(Boolean.FALSE, result.get("forestHex").get("showHarbor"));

    assertEquals(Boolean.TRUE, result.get("desertHex").get("openBoard"));
    assertEquals(Boolean.TRUE, result.get("desertHex").get("showTerrain"));
    assertEquals(Boolean.FALSE, result.get("desertHex").get("showToken"));
    assertEquals(Boolean.FALSE, result.get("desertHex").get("showHarbor"));

    assertEquals(Boolean.TRUE, result.get("seaHex").get("openBoard"));
    assertEquals(Boolean.TRUE, result.get("seaHex").get("showTerrain"));
    assertEquals(Boolean.FALSE, result.get("seaHex").get("showToken"));
    assertEquals(Boolean.FALSE, result.get("seaHex").get("showHarbor"));

    for (String modifyHarborKey : List.of("harbor", "coastalWithHarbor")) {
      assertEquals(Boolean.TRUE, result.get(modifyHarborKey).get("openBoard"));
      assertEquals(Boolean.FALSE, result.get(modifyHarborKey).get("showTerrain"));
      assertEquals(Boolean.FALSE, result.get(modifyHarborKey).get("showToken"));
      assertEquals(Boolean.TRUE, result.get(modifyHarborKey).get("showHarbor"));
      assertEquals("Modify Harbor", result.get(modifyHarborKey).get("harborTitle"));
      assertEquals(Boolean.TRUE, result.get(modifyHarborKey).get("canRemoveHarbor"));
    }

    assertEquals(Boolean.TRUE, result.get("coastalNoHarbor").get("openBoard"));
    assertEquals(Boolean.FALSE, result.get("coastalNoHarbor").get("showTerrain"));
    assertEquals(Boolean.FALSE, result.get("coastalNoHarbor").get("showToken"));
    assertEquals(Boolean.TRUE, result.get("coastalNoHarbor").get("showHarbor"));
    assertEquals("Add Harbor", result.get("coastalNoHarbor").get("harborTitle"));
    assertEquals(Boolean.FALSE, result.get("coastalNoHarbor").get("canRemoveHarbor"));

    for (String viewOnlyKey : List.of("inlandPath", "intersection")) {
      assertEquals(Boolean.FALSE, result.get(viewOnlyKey).get("openBoard"));
      assertEquals(Boolean.FALSE, result.get(viewOnlyKey).get("showTerrain"));
      assertEquals(Boolean.FALSE, result.get(viewOnlyKey).get("showToken"));
      assertEquals(Boolean.FALSE, result.get(viewOnlyKey).get("showHarbor"));
      assertNotNull(result.get(viewOnlyKey).get("hint"));
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void boardSnapshotDiffAndOverridePreservationTrackAndReplayEditsAccurately() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { captureBoardSnapshot, captureBoardOverrides,"
                    + "   applyBoardOverrides, computeBoardDiff } = await import('/js/board-state.js');"
                    + " const makeBoard = () => ({"
                    + "   scenario: 'catan-3-4',"
                    + "   seed: '42',"
                    + "   hexTiles: ["
                    + "     { id: 1, terrain: 'FOREST', numberToken: 6 },"
                    + "     { id: 2, terrain: 'DESERT', numberToken: null }"
                    + "   ],"
                    + "   paths: ["
                    + "     { id: 10, type: 'COASTAL', startIntersectionId: 1, endIntersectionId: 2, harbor: null },"
                    + "     { id: 11, type: 'COASTAL', startIntersectionId: 2, endIntersectionId: 3, harbor: null }"
                    + "   ],"
                    + "   harbors: [{ id: 1, edgeId: 10, type: 'WOOD', intersectionIds: [1, 2] }]"
                    + " });"
                    + " const board = makeBoard();"
                    + " board.paths[0].harbor = board.harbors[0];"
                    + " const baseline = captureBoardSnapshot(board);"
                    + " const initialDiff = computeBoardDiff(baseline, board);"
                    + " board.hexTiles[0].terrain = 'HILLS';"
                    + " const terrainDiff = computeBoardDiff(baseline, board);"
                    + " board.hexTiles[0].terrain = 'FOREST';"
                    + " const revertedTerrainDiff = computeBoardDiff(baseline, board);"
                    + " board.hexTiles[0].numberToken = 8;"
                    + " const tokenDiff = computeBoardDiff(baseline, board);"
                    + " board.harbors = [{ id: 99, edgeId: 10, type: 'WOOD', intersectionIds: [1, 2] }];"
                    + " const sameHarborDiff = computeBoardDiff(baseline, board);"
                    + " board.hexTiles[0].terrain = 'MOUNTAINS';"
                    + " board.harbors.push({ id: 100, edgeId: 11, type: 'ORE', intersectionIds: [2, 3] });"
                    + " const overrides = captureBoardOverrides(board);"
                    + " const freshLayout = makeBoard();"
                    + " freshLayout.paths[0].harbor = freshLayout.harbors[0];"
                    + " applyBoardOverrides(freshLayout, overrides);"
                    + " const replayedDiff = computeBoardDiff(baseline, freshLayout);"
                    + " return {"
                    + "   initialModified: initialDiff.isModified,"
                    + "   terrainModified: terrainDiff.hasTerrainChanges,"
                    + "   revertedModified: revertedTerrainDiff.isModified,"
                    + "   tokenModified: tokenDiff.hasTokenChanges,"
                    + "   sameHarborModified: sameHarborDiff.hasHarborChanges,"
                    + "   replayedTerrain: freshLayout.hexTiles[0].terrain,"
                    + "   replayedToken: freshLayout.hexTiles[0].numberToken,"
                    + "   replayedHarborCount: freshLayout.harbors.length,"
                    + "   replayedPath11Harbor: freshLayout.paths[1].harbor?.type,"
                    + "   replayedIsModified: replayedDiff.isModified"
                    + " };"
                    + "}");

    assertEquals(Boolean.FALSE, result.get("initialModified"));
    assertEquals(Boolean.TRUE, result.get("terrainModified"));
    assertEquals(Boolean.FALSE, result.get("revertedModified"));
    assertEquals(Boolean.TRUE, result.get("tokenModified"));
    assertEquals(Boolean.FALSE, result.get("sameHarborModified"));
    assertEquals("MOUNTAINS", result.get("replayedTerrain"));
    assertEquals(8, ((Number) result.get("replayedToken")).intValue());
    assertEquals(2, ((Number) result.get("replayedHarborCount")).intValue());
    assertEquals("ORE", result.get("replayedPath11Harbor"));
    assertEquals(Boolean.TRUE, result.get("replayedIsModified"));
  }

  @Test
  @SuppressWarnings("unchecked")
  void restoreBoardFromSnapshotRevertsAllEditsWhilePreservingLayoutCoordinates() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { captureBoardSnapshot, restoreBoardFromSnapshot, computeBoardDiff } ="
                    + "   await import('/js/board-state.js');"
                    + " const board = {"
                    + "   scenario: 'catan-3-4',"
                    + "   seed: '77',"
                    + "   orientation: 'pointy',"
                    + "   hexRadius: 40,"
                    + "   hexTiles: ["
                    + "     { id: 1, terrain: 'FOREST', numberToken: 6, centerX: 100, centerY: 120 },"
                    + "     { id: 2, terrain: 'DESERT', numberToken: null, centerX: 200, centerY: 120 }"
                    + "   ],"
                    + "   paths: ["
                    + "     { id: 10, type: 'COASTAL', startIntersectionId: 1, endIntersectionId: 2, harbor: null },"
                    + "     { id: 11, type: 'COASTAL', startIntersectionId: 2, endIntersectionId: 3, harbor: null }"
                    + "   ],"
                    + "   harbors: [{ id: 1, edgeId: 10, type: 'WOOD', intersectionIds: [1, 2] }]"
                    + " };"
                    + " board.paths[0].harbor = board.harbors[0];"
                    + " const baseline = captureBoardSnapshot(board);"
                    + " board.hexTiles[0].terrain = 'DESERT';"
                    + " board.hexTiles[0].numberToken = null;"
                    + " board.hexTiles[1].terrain = 'HILLS';"
                    + " board.hexTiles[1].numberToken = 8;"
                    + " board.paths[0].harbor = null;"
                    + " board.harbors = [{ id: 5, edgeId: 11, type: 'ORE', intersectionIds: [2, 3] }];"
                    + " board.paths[1].harbor = board.harbors[0];"
                    + " board.orientation = 'flat';"
                    + " board.hexRadius = 52;"
                    + " board.hexTiles[0].centerX = 333;"
                    + " board.hexTiles[0].centerY = 444;"
                    + " restoreBoardFromSnapshot(board, baseline);"
                    + " const diff = computeBoardDiff(baseline, board);"
                    + " return {"
                    + "   isModified: diff.isModified,"
                    + "   tile1Terrain: board.hexTiles[0].terrain,"
                    + "   tile1Token: board.hexTiles[0].numberToken,"
                    + "   tile2Terrain: board.hexTiles[1].terrain,"
                    + "   tile2Token: board.hexTiles[1].numberToken,"
                    + "   harborCount: board.harbors.length,"
                    + "   path10Harbor: board.paths[0].harbor?.type ?? null,"
                    + "   path11Harbor: board.paths[1].harbor?.type ?? null,"
                    + "   orientation: board.orientation,"
                    + "   hexRadius: board.hexRadius,"
                    + "   centerX: board.hexTiles[0].centerX,"
                    + "   centerY: board.hexTiles[0].centerY"
                    + " };"
                    + "}");

    assertEquals(Boolean.FALSE, result.get("isModified"));
    assertEquals("FOREST", result.get("tile1Terrain"));
    assertEquals(6, ((Number) result.get("tile1Token")).intValue());
    assertEquals("DESERT", result.get("tile2Terrain"));
    assertEquals(null, result.get("tile2Token"));
    assertEquals(1, ((Number) result.get("harborCount")).intValue());
    assertEquals("WOOD", result.get("path10Harbor"));
    assertEquals(null, result.get("path11Harbor"));
    assertEquals("flat", result.get("orientation"));
    assertEquals(52, ((Number) result.get("hexRadius")).intValue());
    assertEquals(333, ((Number) result.get("centerX")).intValue());
    assertEquals(444, ((Number) result.get("centerY")).intValue());
  }

  @Test
  @SuppressWarnings("unchecked")
  void cssThemeTokensLoadFromColorsCssWithoutMissingVariables() {
    List<String> consoleWarnings = new ArrayList<>();
    page.onConsoleMessage(
        msg -> {
          if ("warning".equals(msg.type())) {
            consoleWarnings.add(msg.text());
          }
        });

    openApp();

    Map<String, Object> theme =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { loadThemeFromCss } = await import('/js/theme.js');"
                    + " return loadThemeFromCss();"
                    + "}");

    assertTrue(
        consoleWarnings.stream().noneMatch(w -> w.contains("Missing CSS color variable")),
        () -> "Unexpected missing CSS color variable warnings: " + consoleWarnings);

    Map<String, Map<String, Object>> terrains =
        (Map<String, Map<String, Object>>) theme.get("terrains");
    for (String key :
        List.of("FOREST", "PASTURE", "FIELDS", "HILLS", "MOUNTAINS", "DESERT", "SEA")) {
      Map<String, Object> style = terrains.get(key);
      assertNotNull(style, "Missing terrain style: " + key);
      assertFalse(String.valueOf(style.get("fill")).isBlank(), "Blank fill for " + key);
      assertFalse(String.valueOf(style.get("text")).isBlank(), "Blank text for " + key);
      assertFalse(String.valueOf(style.get("label")).isBlank(), "Blank label for " + key);
    }
    assertEquals("#2d6a4f", terrains.get("FOREST").get("fill"));
    assertEquals("#e9d8a6", terrains.get("DESERT").get("fill"));

    Map<String, Map<String, Object>> harbors =
        (Map<String, Map<String, Object>>) theme.get("harbors");
    for (String key : List.of("GENERIC", "WOOD", "SHEEP", "WHEAT", "BRICK", "ORE")) {
      Map<String, Object> style = harbors.get(key);
      assertNotNull(style, "Missing harbor style: " + key);
      assertFalse(String.valueOf(style.get("fill")).isBlank(), "Blank harbor fill for " + key);
      assertFalse(String.valueOf(style.get("text")).isBlank(), "Blank harbor text for " + key);
      assertFalse(String.valueOf(style.get("ratio")).isBlank(), "Blank harbor ratio for " + key);
      assertFalse(String.valueOf(style.get("label")).isBlank(), "Blank harbor label for " + key);
    }
    assertEquals("3:1", harbors.get("GENERIC").get("ratio"));
    assertEquals("2:1", harbors.get("WOOD").get("ratio"));

    Map<String, Map<String, Object>> paths = (Map<String, Map<String, Object>>) theme.get("paths");
    for (String key : List.of("INLAND", "COASTAL", "SEA", "RIVER")) {
      Map<String, Object> style = paths.get(key);
      assertNotNull(style, "Missing path style: " + key);
      assertFalse(String.valueOf(style.get("stroke")).isBlank(), "Blank stroke for " + key);
      assertFalse(String.valueOf(style.get("hover")).isBlank(), "Blank hover for " + key);
      assertFalse(String.valueOf(style.get("selected")).isBlank(), "Blank selected for " + key);
      assertTrue(((Number) style.get("widthFactor")).doubleValue() > 0);
    }

    Map<String, Object> boardColors = (Map<String, Object>) theme.get("board");
    for (String key :
        List.of(
            "terrainDefaultFill",
            "hexSelectedStroke",
            "hexLabelText",
            "tokenChitFill",
            "tokenChitStroke",
            "tokenTextNormal",
            "tokenTextHighProb",
            "intersectionFill",
            "intersectionSelectedFill",
            "intersectionSelectedStroke",
            "harborStroke",
            "harborSelectedStroke")) {
      assertNotNull(boardColors.get(key), "Missing board color key: " + key);
      assertFalse(String.valueOf(boardColors.get(key)).isBlank(), "Blank board color: " + key);
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void touchingHexTilesHelperDeduplicatesAndSortsEndpointAdjacencies() {
    openApp();

    Map<String, Object> result =
        (Map<String, Object>)
            page.evaluate(
                "async () => {"
                    + " const { state, getBoardHarbors, getTouchingHexTilesForIntersections } ="
                    + "   await import('/js/board-state.js');"
                    + " const harbor = getBoardHarbors()[0];"
                    + " const tiles = getTouchingHexTilesForIntersections(harbor.intersectionIds);"
                    + " const expectedIds = [...new Set("
                    + "   harbor.intersectionIds.flatMap("
                    + "     (id) => state.intersectionMap.get(id)?.adjacentHexTileIds || []"
                    + "   )"
                    + " )].sort((a, b) => a - b);"
                    + " return {"
                    + "   actualIds: tiles.map((t) => t.id),"
                    + "   expectedIds"
                    + " };"
                    + "}");

    List<?> actualIds = (List<?>) result.get("actualIds");
    List<?> expectedIds = (List<?>) result.get("expectedIds");
    assertFalse(actualIds.isEmpty());
    assertEquals(expectedIds, actualIds);
  }
}
