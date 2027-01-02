package com.caliyeti.catanboardanalyzer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;

/**
 * Verifies pure frontend ES module helpers (geometry, hit-testing math, token clearing, CSS theme
 * token loading, and board-state lookups) in a real Chromium engine via dynamic {@code import()}.
 */
class FrontendJsHelpersUiTest extends AbstractPlaywrightUiTest {

  private static final double EPSILON = 1e-6;

  @Test
  void calculateAutoRadiusHandlesOrientationsScenariosAndMinimumClamp() {
    openApp();

    Map<String, Object> result =
        evalMap(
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

    assertEquals(24, requireNumber(result, "padding").intValue());

    double sqrt3 = Math.sqrt(3.0);
    double availW = 1000.0 - 48.0;
    double availH = 800.0 - 48.0;

    double expectedPointy34 = Math.min(availW / (6.2 * sqrt3), availH / 9.5);
    double expectedFlat34 = Math.min(availW / 9.5, availH / (6.2 * sqrt3));
    double expectedPointy56 = Math.min(availW / (7.2 * sqrt3), availH / 12.5);
    double expectedFlat56 = Math.min(availW / 12.5, availH / (7.2 * sqrt3));

    double pointy34 = requireNumber(result, "pointy34").doubleValue();
    double flat34 = requireNumber(result, "flat34").doubleValue();
    double pointy56 = requireNumber(result, "pointy56").doubleValue();
    double flat56 = requireNumber(result, "flat56").doubleValue();
    double numeric30 = requireNumber(result, "numeric30").doubleValue();

    assertEquals(expectedPointy34, pointy34, EPSILON);
    assertEquals(expectedFlat34, flat34, EPSILON);
    assertEquals(expectedPointy56, pointy56, EPSILON);
    assertEquals(expectedFlat56, flat56, EPSILON);
    assertEquals(pointy56, numeric30, EPSILON);

    assertTrue(pointy56 < pointy34, "5-6 player board should yield a smaller radius than 3-4");
    assertTrue(flat56 < flat34, "5-6 player flat board should yield a smaller radius than 3-4");

    double widePointy = requireNumber(result, "widePointy").doubleValue();
    double wideFlat = requireNumber(result, "wideFlat").doubleValue();
    assertTrue(
        widePointy > wideFlat,
        "On a wide height-constrained viewport, pointy-top fits a larger radius than flat-top");

    double tinyClamped = requireNumber(result, "tinyClamped").doubleValue();
    assertEquals(10.0, tinyClamped, EPSILON);
  }

  @Test
  void resolveBestFitOrientationMaximizesHexRadiusAndHandlesTiesAndExplicitOverrides() {
    openApp();

    Map<String, Object> result =
        evalMap(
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
  void isPointInPolygonClassifiesInsideOutsideAndInvalidPolygons() {
    openApp();

    Map<String, Object> result =
        evalMap(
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
  void pointToSegmentDistanceHandlesInteriorEndpointsAndZeroLengthSegments() {
    openApp();

    Map<String, Object> result =
        evalMap(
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

    assertEquals(0.0, requireNumber(result, "onSegment").doubleValue(), EPSILON);
    assertEquals(4.0, requireNumber(result, "perpendicular").doubleValue(), EPSILON);
    assertEquals(5.0, requireNumber(result, "pastStart").doubleValue(), EPSILON);
    assertEquals(5.0, requireNumber(result, "pastEnd").doubleValue(), EPSILON);
    assertEquals(5.0, requireNumber(result, "zeroLength").doubleValue(), EPSILON);
  }

  @Test
  void getHarborPolygonBuildsOutwardFacingPentagonWithInteriorCenter() {
    openApp();

    Map<String, Object> result =
        evalMap(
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

    assertEquals(5, requireNumber(result, "pointCount").intValue());
    assertEquals(4.8, requireNumber(result, "gap").doubleValue(), EPSILON);
    assertEquals(0.0, requireNumber(result, "ox").doubleValue(), EPSILON);
    assertEquals(-1.0, requireNumber(result, "oy").doubleValue(), EPSILON);
    assertEquals(1.0, requireNumber(result, "tx").doubleValue(), EPSILON);
    assertEquals(0.0, requireNumber(result, "ty").doubleValue(), EPSILON);

    double expectedBaseWidth = Math.min(50.0 * 0.78, 40.0 * 0.92);
    double expectedHeight = 3.0 * Math.sqrt(3.0) * (expectedBaseWidth / 10.0);
    assertEquals(expectedBaseWidth, requireNumber(result, "baseWidth").doubleValue(), EPSILON);
    assertEquals(expectedHeight, requireNumber(result, "height").doubleValue(), EPSILON);
    assertEquals(Boolean.TRUE, result.get("centerInside"));
    assertEquals(-1.0, requireNumber(result, "flippedOy").doubleValue(), EPSILON);
    assertEquals(-1.0, requireNumber(result, "zeroNormalOy").doubleValue(), EPSILON);
  }

  @Test
  void getPipsForNumberReturnsOfficialProbabilitiesForAllDiceNumbersAndZeroOtherwise() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { getPipsForNumber } = await import('/js/geometry.js');"
                + " return {"
                + "   n2: getPipsForNumber(2),"
                + "   n3: getPipsForNumber(3),"
                + "   n4: getPipsForNumber(4),"
                + "   n5: getPipsForNumber(5),"
                + "   n6: getPipsForNumber(6),"
                + "   n7: getPipsForNumber(7),"
                + "   n8: getPipsForNumber(8),"
                + "   n9: getPipsForNumber(9),"
                + "   n10: getPipsForNumber(10),"
                + "   n11: getPipsForNumber(11),"
                + "   n12: getPipsForNumber(12),"
                + "   str6: getPipsForNumber('6'),"
                + "   nullVal: getPipsForNumber(null),"
                + "   undefVal: getPipsForNumber(undefined),"
                + "   emptyVal: getPipsForNumber(''),"
                + "   lowVal: getPipsForNumber(1),"
                + "   highVal: getPipsForNumber(13),"
                + "   floatVal: getPipsForNumber(6.5),"
                + "   nanVal: getPipsForNumber('abc')"
                + " };"
                + "}");

    assertEquals(1, requireNumber(result, "n2").intValue());
    assertEquals(2, requireNumber(result, "n3").intValue());
    assertEquals(3, requireNumber(result, "n4").intValue());
    assertEquals(4, requireNumber(result, "n5").intValue());
    assertEquals(5, requireNumber(result, "n6").intValue());
    assertEquals(0, requireNumber(result, "n7").intValue());
    assertEquals(5, requireNumber(result, "n8").intValue());
    assertEquals(4, requireNumber(result, "n9").intValue());
    assertEquals(3, requireNumber(result, "n10").intValue());
    assertEquals(2, requireNumber(result, "n11").intValue());
    assertEquals(1, requireNumber(result, "n12").intValue());
    assertEquals(5, requireNumber(result, "str6").intValue());
    assertEquals(0, requireNumber(result, "nullVal").intValue());
    assertEquals(0, requireNumber(result, "undefVal").intValue());
    assertEquals(0, requireNumber(result, "emptyVal").intValue());
    assertEquals(0, requireNumber(result, "lowVal").intValue());
    assertEquals(0, requireNumber(result, "highVal").intValue());
    assertEquals(0, requireNumber(result, "floatVal").intValue());
    assertEquals(0, requireNumber(result, "nanVal").intValue());
  }

  @Test
  void getNumberDiscLayoutPositionsCenteredPipsInsideChitAcrossRadiusRange() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { getNumberDiscLayout, getPipsForNumber } ="
                + "   await import('/js/geometry.js');"
                + " const radii = [10, 25, 45, 80, 120];"
                + " const tokens = [2, 3, 4, 5, 6, 8, 9, 10, 11, 12];"
                + " let allCountMatch = true;"
                + " let allInsideChit = true;"
                + " let allCentered = true;"
                + " let allBelowNumber = true;"
                + " for (const r of radii) {"
                + "   for (const t of tokens) {"
                + "     const d = getNumberDiscLayout(200, 150, r, t);"
                + "     if (d.pipCount !== getPipsForNumber(t) || d.pipPoints.length !== d.pipCount) {"
                + "       allCountMatch = false;"
                + "     }"
                + "     if (!(d.numberY < d.chitCenterY && d.pipY > d.chitCenterY)) {"
                + "       allBelowNumber = false;"
                + "     }"
                + "     const avgX = d.pipPoints.reduce((s, p) => s + p.x, 0) / d.pipPoints.length;"
                + "     if (Math.abs(avgX - d.chitCenterX) > 1e-6) {"
                + "       allCentered = false;"
                + "     }"
                + "     for (const p of d.pipPoints) {"
                + "       const edgeDist = Math.hypot(p.x - d.chitCenterX, p.y - d.chitCenterY) + d.pipRadius;"
                + "       if (edgeDist >= d.chitRadius) {"
                + "         allInsideChit = false;"
                + "       }"
                + "     }"
                + "   }"
                + " }"
                + " return { allCountMatch, allInsideChit, allCentered, allBelowNumber };"
                + "}");

    assertEquals(Boolean.TRUE, result.get("allCountMatch"));
    assertEquals(Boolean.TRUE, result.get("allInsideChit"));
    assertEquals(Boolean.TRUE, result.get("allCentered"));
    assertEquals(Boolean.TRUE, result.get("allBelowNumber"));
  }

  @Test
  void isClearTokenValueRecognizesClearTokensAndRejectsNumericTokens() {
    openApp();

    Map<String, Object> result =
        evalMap(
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
  void parseSeedInputHandlesTextNumericBlankAndMaxLength() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { MAX_SEED_LENGTH, parseSeedInput } = await import('/js/ui.js');"
                + " return {"
                + "   maxLen: MAX_SEED_LENGTH,"
                + "   blank: parseSeedInput('   '),"
                + "   positive: parseSeedInput('42'),"
                + "   negative: parseSeedInput('-99'),"
                + "   maxLong: parseSeedInput('9223372036854775807'),"
                + "   namedText: parseSeedInput('  friday night #1  '),"
                + "   exactMax: parseSeedInput('a'.repeat(MAX_SEED_LENGTH)),"
                + "   tooLong: parseSeedInput('a'.repeat(MAX_SEED_LENGTH + 1))"
                + " };"
                + "}");

    assertEquals(128, requireNumber(result, "maxLen").intValue());

    Map<String, Object> blank = requireMap(result, "blank");
    assertEquals(Boolean.TRUE, blank.get("valid"));
    assertNull(blank.get("seed"));

    Map<String, Object> positive = requireMap(result, "positive");
    assertEquals(Boolean.TRUE, positive.get("valid"));
    assertEquals("42", positive.get("seed"));

    Map<String, Object> negative = requireMap(result, "negative");
    assertEquals(Boolean.TRUE, negative.get("valid"));
    assertEquals("-99", negative.get("seed"));

    Map<String, Object> maxLong = requireMap(result, "maxLong");
    assertEquals(Boolean.TRUE, maxLong.get("valid"));
    assertEquals("9223372036854775807", maxLong.get("seed"));

    Map<String, Object> namedText = requireMap(result, "namedText");
    assertEquals(Boolean.TRUE, namedText.get("valid"));
    assertEquals("friday night #1", namedText.get("seed"));

    Map<String, Object> exactMax = requireMap(result, "exactMax");
    assertEquals(Boolean.TRUE, exactMax.get("valid"));
    assertEquals("a".repeat(128), exactMax.get("seed"));

    Map<String, Object> tooLong = requireMap(result, "tooLong");
    assertEquals(Boolean.FALSE, tooLong.get("valid"));
    assertFalse(String.valueOf(tooLong.get("error")).isBlank());
  }

  @Test
  void buildBoardQueryParamsOmitsSeedWhenUnsetAndIncludesSeedWhenProvided() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { buildBoardQueryParams } = await import('/js/api.js');"
                + " const base = {"
                + "   orientation: 'pointy',"
                + "   scenario: 'catan-3-4',"
                + "   hexRadius: '40.00',"
                + "   canvasWidth: 800,"
                + "   canvasHeight: 600"
                + " };"
                + " const withNull = buildBoardQueryParams({ ...base, seed: null });"
                + " const withUndefined = buildBoardQueryParams({ ...base });"
                + " const withBlank = buildBoardQueryParams({ ...base, seed: '   ' });"
                + " const withNumeric = buildBoardQueryParams({ ...base, seed: '42' });"
                + " const withNamed = buildBoardQueryParams({"
                + "   ...base,"
                + "   seed: '  friday-night  ',"
                + "   boardGenerationRestrictions: ['RECOMMENDED_HARBOR_PLACEMENT']"
                + " });"
                + " return {"
                + "   nullHasSeed: withNull.has('seed'),"
                + "   undefinedHasSeed: withUndefined.has('seed'),"
                + "   blankHasSeed: withBlank.has('seed'),"
                + "   nullHasRestrictions: withNull.has('boardGenerationRestrictions'),"
                + "   numericSeed: withNumeric.get('seed'),"
                + "   namedSeed: withNamed.get('seed'),"
                + "   namedRestrictions: withNamed.get('boardGenerationRestrictions')"
                + " };"
                + "}");

    assertEquals(Boolean.FALSE, result.get("nullHasSeed"));
    assertEquals(Boolean.FALSE, result.get("undefinedHasSeed"));
    assertEquals(Boolean.FALSE, result.get("blankHasSeed"));
    assertEquals(Boolean.FALSE, result.get("nullHasRestrictions"));
    assertEquals("42", result.get("numericSeed"));
    assertEquals("friday-night", result.get("namedSeed"));
    assertEquals("RECOMMENDED_HARBOR_PLACEMENT", result.get("namedRestrictions"));
  }

  @Test
  void getModifyBoardVisibilityResolvesContextAwarePalettesForEverySelectionType() {
    openApp();

    Map<String, Map<String, Object>> result =
        evalNestedMap(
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

    Map<String, Object> none = requireEntry(result, "none");
    assertEquals(Boolean.FALSE, none.get("openBoard"));
    assertEquals(Boolean.FALSE, none.get("showTerrain"));
    assertEquals(Boolean.FALSE, none.get("showToken"));
    assertEquals(Boolean.FALSE, none.get("showHarbor"));
    assertNotNull(none.get("hint"));

    Map<String, Object> forestHex = requireEntry(result, "forestHex");
    assertEquals(Boolean.TRUE, forestHex.get("openBoard"));
    assertEquals(Boolean.TRUE, forestHex.get("showTerrain"));
    assertEquals(Boolean.TRUE, forestHex.get("showToken"));
    assertEquals(Boolean.FALSE, forestHex.get("showHarbor"));

    Map<String, Object> desertHex = requireEntry(result, "desertHex");
    assertEquals(Boolean.TRUE, desertHex.get("openBoard"));
    assertEquals(Boolean.TRUE, desertHex.get("showTerrain"));
    assertEquals(Boolean.FALSE, desertHex.get("showToken"));
    assertEquals(Boolean.FALSE, desertHex.get("showHarbor"));

    Map<String, Object> seaHex = requireEntry(result, "seaHex");
    assertEquals(Boolean.TRUE, seaHex.get("openBoard"));
    assertEquals(Boolean.TRUE, seaHex.get("showTerrain"));
    assertEquals(Boolean.FALSE, seaHex.get("showToken"));
    assertEquals(Boolean.FALSE, seaHex.get("showHarbor"));

    for (String modifyHarborKey : List.of("harbor", "coastalWithHarbor")) {
      Map<String, Object> entry = requireEntry(result, modifyHarborKey);
      assertEquals(Boolean.TRUE, entry.get("openBoard"));
      assertEquals(Boolean.FALSE, entry.get("showTerrain"));
      assertEquals(Boolean.FALSE, entry.get("showToken"));
      assertEquals(Boolean.TRUE, entry.get("showHarbor"));
      assertEquals("Modify Harbor", entry.get("harborTitle"));
      assertEquals(Boolean.TRUE, entry.get("canRemoveHarbor"));
    }

    Map<String, Object> coastalNoHarbor = requireEntry(result, "coastalNoHarbor");
    assertEquals(Boolean.TRUE, coastalNoHarbor.get("openBoard"));
    assertEquals(Boolean.FALSE, coastalNoHarbor.get("showTerrain"));
    assertEquals(Boolean.FALSE, coastalNoHarbor.get("showToken"));
    assertEquals(Boolean.TRUE, coastalNoHarbor.get("showHarbor"));
    assertEquals("Add Harbor", coastalNoHarbor.get("harborTitle"));
    assertEquals(Boolean.FALSE, coastalNoHarbor.get("canRemoveHarbor"));

    for (String viewOnlyKey : List.of("inlandPath", "intersection")) {
      Map<String, Object> entry = requireEntry(result, viewOnlyKey);
      assertEquals(Boolean.FALSE, entry.get("openBoard"));
      assertEquals(Boolean.FALSE, entry.get("showTerrain"));
      assertEquals(Boolean.FALSE, entry.get("showToken"));
      assertEquals(Boolean.FALSE, entry.get("showHarbor"));
      assertNotNull(entry.get("hint"));
    }
  }

  @Test
  void boardSnapshotDiffAndOverridePreservationTrackAndReplayEditsAccurately() {
    openApp();

    Map<String, Object> result =
        evalMap(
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
    assertEquals(8, requireNumber(result, "replayedToken").intValue());
    assertEquals(2, requireNumber(result, "replayedHarborCount").intValue());
    assertEquals("ORE", result.get("replayedPath11Harbor"));
    assertEquals(Boolean.TRUE, result.get("replayedIsModified"));
  }

  @Test
  void restoreBoardFromSnapshotRevertsAllEditsWhilePreservingLayoutCoordinates() {
    openApp();

    Map<String, Object> result =
        evalMap(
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
    assertEquals(6, requireNumber(result, "tile1Token").intValue());
    assertEquals("DESERT", result.get("tile2Terrain"));
    assertNull(result.get("tile2Token"));
    assertEquals(1, requireNumber(result, "harborCount").intValue());
    assertEquals("WOOD", result.get("path10Harbor"));
    assertNull(result.get("path11Harbor"));
    assertEquals("flat", result.get("orientation"));
    assertEquals(52, requireNumber(result, "hexRadius").intValue());
    assertEquals(333, requireNumber(result, "centerX").intValue());
    assertEquals(444, requireNumber(result, "centerY").intValue());
  }

  @Test
  void restoreTerrainsFromSnapshotRevertsOnlyTerrainsAndHandlesDesertTransitions() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { captureBoardSnapshot, restoreTerrainsFromSnapshot, computeBoardDiff } ="
                + "   await import('/js/board-state.js');"
                + " const board = {"
                + "   scenario: 'catan-3-4',"
                + "   seed: '88',"
                + "   orientation: 'pointy',"
                + "   hexRadius: 42,"
                + "   hexTiles: ["
                + "     { id: 1, terrain: 'FOREST', numberToken: 6, centerX: 100, centerY: 120 },"
                + "     { id: 2, terrain: 'HILLS', numberToken: 8, centerX: 200, centerY: 120 },"
                + "     { id: 3, terrain: 'DESERT', numberToken: null, centerX: 300, centerY: 120 },"
                + "     { id: 4, terrain: 'PASTURE', numberToken: 5, centerX: 400, centerY: 120 }"
                + "   ],"
                + "   paths: ["
                + "     { id: 10, type: 'COASTAL', startIntersectionId: 1, endIntersectionId: 2, harbor: null }"
                + "   ],"
                + "   harbors: [{ id: 1, edgeId: 10, type: 'WOOD', intersectionIds: [1, 2] }]"
                + " };"
                + " board.paths[0].harbor = board.harbors[0];"
                + " const baseline = captureBoardSnapshot(board);"
                + " board.hexTiles[0].terrain = 'MOUNTAINS';"
                + " board.hexTiles[0].numberToken = 9;"
                + " board.hexTiles[1].terrain = 'DESERT';"
                + " board.hexTiles[1].numberToken = null;"
                + " board.hexTiles[2].terrain = 'FIELDS';"
                + " board.hexTiles[2].numberToken = 10;"
                + " board.hexTiles[3].numberToken = null;"
                + " board.harbors[0].type = 'ORE';"
                + " board.orientation = 'flat';"
                + " board.hexTiles[0].centerX = 555;"
                + " restoreTerrainsFromSnapshot(board, baseline);"
                + " const diff = computeBoardDiff(baseline, board);"
                + " return {"
                + "   hasTerrainChanges: diff.hasTerrainChanges,"
                + "   hasTokenChanges: diff.hasTokenChanges,"
                + "   hasHarborChanges: diff.hasHarborChanges,"
                + "   isModified: diff.isModified,"
                + "   t1Terrain: board.hexTiles[0].terrain,"
                + "   t1Token: board.hexTiles[0].numberToken,"
                + "   t2Terrain: board.hexTiles[1].terrain,"
                + "   t2Token: board.hexTiles[1].numberToken,"
                + "   t3Terrain: board.hexTiles[2].terrain,"
                + "   t3Token: board.hexTiles[2].numberToken,"
                + "   t4Terrain: board.hexTiles[3].terrain,"
                + "   t4Token: board.hexTiles[3].numberToken,"
                + "   harborType: board.harbors[0].type,"
                + "   orientation: board.orientation,"
                + "   centerX: board.hexTiles[0].centerX"
                + " };"
                + "}");

    assertEquals(Boolean.FALSE, result.get("hasTerrainChanges"));
    assertEquals(Boolean.TRUE, result.get("hasTokenChanges"));
    assertEquals(Boolean.TRUE, result.get("hasHarborChanges"));
    assertEquals(Boolean.TRUE, result.get("isModified"));
    assertEquals("FOREST", result.get("t1Terrain"));
    assertEquals(9, requireNumber(result, "t1Token").intValue());
    assertEquals("HILLS", result.get("t2Terrain"));
    assertEquals(8, requireNumber(result, "t2Token").intValue());
    assertEquals("DESERT", result.get("t3Terrain"));
    assertNull(result.get("t3Token"));
    assertEquals("PASTURE", result.get("t4Terrain"));
    assertNull(result.get("t4Token"));
    assertEquals("ORE", result.get("harborType"));
    assertEquals("flat", result.get("orientation"));
    assertEquals(555, requireNumber(result, "centerX").intValue());
  }

  @Test
  void restoreTokensFromSnapshotRevertsOnlyTokensAndKeepsNonTokenTerrainsNull() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { captureBoardSnapshot, restoreTokensFromSnapshot, computeBoardDiff } ="
                + "   await import('/js/board-state.js');"
                + " const board = {"
                + "   scenario: 'catan-3-4',"
                + "   seed: '91',"
                + "   orientation: 'pointy',"
                + "   hexRadius: 42,"
                + "   hexTiles: ["
                + "     { id: 1, terrain: 'FOREST', numberToken: 6, centerX: 100, centerY: 120 },"
                + "     { id: 2, terrain: 'HILLS', numberToken: 8, centerX: 200, centerY: 120 },"
                + "     { id: 3, terrain: 'DESERT', numberToken: null, centerX: 300, centerY: 120 },"
                + "     { id: 4, terrain: 'PASTURE', numberToken: 5, centerX: 400, centerY: 120 }"
                + "   ],"
                + "   paths: ["
                + "     { id: 10, type: 'COASTAL', startIntersectionId: 1, endIntersectionId: 2, harbor: null }"
                + "   ],"
                + "   harbors: [{ id: 1, edgeId: 10, type: 'WOOD', intersectionIds: [1, 2] }]"
                + " };"
                + " board.paths[0].harbor = board.harbors[0];"
                + " const baseline = captureBoardSnapshot(board);"
                + " board.hexTiles[1].terrain = 'DESERT';"
                + " board.hexTiles[1].numberToken = null;"
                + " const desertOnlyDiff = computeBoardDiff(baseline, board);"
                + " board.hexTiles[0].terrain = 'MOUNTAINS';"
                + " board.hexTiles[0].numberToken = 9;"
                + " board.hexTiles[2].terrain = 'FIELDS';"
                + " board.hexTiles[2].numberToken = 10;"
                + " board.hexTiles[3].numberToken = null;"
                + " board.harbors[0].type = 'ORE';"
                + " board.orientation = 'flat';"
                + " board.hexTiles[0].centerX = 666;"
                + " restoreTokensFromSnapshot(board, baseline);"
                + " const diff = computeBoardDiff(baseline, board);"
                + " return {"
                + "   desertOnlyHasTerrain: desertOnlyDiff.hasTerrainChanges,"
                + "   desertOnlyHasToken: desertOnlyDiff.hasTokenChanges,"
                + "   hasTerrainChanges: diff.hasTerrainChanges,"
                + "   hasTokenChanges: diff.hasTokenChanges,"
                + "   hasHarborChanges: diff.hasHarborChanges,"
                + "   isModified: diff.isModified,"
                + "   t1Terrain: board.hexTiles[0].terrain,"
                + "   t1Token: board.hexTiles[0].numberToken,"
                + "   t2Terrain: board.hexTiles[1].terrain,"
                + "   t2Token: board.hexTiles[1].numberToken,"
                + "   t3Terrain: board.hexTiles[2].terrain,"
                + "   t3Token: board.hexTiles[2].numberToken,"
                + "   t4Terrain: board.hexTiles[3].terrain,"
                + "   t4Token: board.hexTiles[3].numberToken,"
                + "   harborType: board.harbors[0].type,"
                + "   orientation: board.orientation,"
                + "   centerX: board.hexTiles[0].centerX"
                + " };"
                + "}");

    assertEquals(Boolean.TRUE, result.get("desertOnlyHasTerrain"));
    assertEquals(Boolean.FALSE, result.get("desertOnlyHasToken"));
    assertEquals(Boolean.TRUE, result.get("hasTerrainChanges"));
    assertEquals(Boolean.FALSE, result.get("hasTokenChanges"));
    assertEquals(Boolean.TRUE, result.get("hasHarborChanges"));
    assertEquals(Boolean.TRUE, result.get("isModified"));
    assertEquals("MOUNTAINS", result.get("t1Terrain"));
    assertEquals(6, requireNumber(result, "t1Token").intValue());
    assertEquals("DESERT", result.get("t2Terrain"));
    assertNull(result.get("t2Token"));
    assertEquals("FIELDS", result.get("t3Terrain"));
    assertNull(result.get("t3Token"));
    assertEquals("PASTURE", result.get("t4Terrain"));
    assertEquals(5, requireNumber(result, "t4Token").intValue());
    assertEquals("ORE", result.get("harborType"));
    assertEquals("flat", result.get("orientation"));
    assertEquals(666, requireNumber(result, "centerX").intValue());
  }

  @Test
  void restoreHarborsFromSnapshotRevertsOnlyHarborsAndResyncsPathReferences() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { captureBoardSnapshot, restoreHarborsFromSnapshot, computeBoardDiff } ="
                + "   await import('/js/board-state.js');"
                + " const board = {"
                + "   scenario: 'catan-3-4',"
                + "   seed: '92',"
                + "   orientation: 'pointy',"
                + "   hexRadius: 42,"
                + "   hexTiles: ["
                + "     { id: 1, terrain: 'FOREST', numberToken: 6, centerX: 100, centerY: 120 }"
                + "   ],"
                + "   paths: ["
                + "     { id: 10, type: 'COASTAL', startIntersectionId: 1, endIntersectionId: 2, harbor: null },"
                + "     { id: 11, type: 'COASTAL', startIntersectionId: 2, endIntersectionId: 3, harbor: null }"
                + "   ],"
                + "   harbors: [{ id: 1, edgeId: 10, type: 'WOOD', intersectionIds: [1, 2] }]"
                + " };"
                + " board.paths[0].harbor = board.harbors[0];"
                + " const baseline = captureBoardSnapshot(board);"
                + " board.hexTiles[0].terrain = 'HILLS';"
                + " board.hexTiles[0].numberToken = 9;"
                + " board.paths[0].harbor = null;"
                + " const added = { id: 9, edgeId: 11, type: 'ORE', intersectionIds: [2, 3] };"
                + " board.harbors = [added];"
                + " board.paths[1].harbor = added;"
                + " board.orientation = 'flat';"
                + " board.hexTiles[0].centerX = 777;"
                + " restoreHarborsFromSnapshot(board, baseline);"
                + " const diff = computeBoardDiff(baseline, board);"
                + " return {"
                + "   hasTerrainChanges: diff.hasTerrainChanges,"
                + "   hasTokenChanges: diff.hasTokenChanges,"
                + "   hasHarborChanges: diff.hasHarborChanges,"
                + "   isModified: diff.isModified,"
                + "   t1Terrain: board.hexTiles[0].terrain,"
                + "   t1Token: board.hexTiles[0].numberToken,"
                + "   harborCount: board.harbors.length,"
                + "   path10Harbor: board.paths[0].harbor?.type ?? null,"
                + "   path10SameRef: board.paths[0].harbor === board.harbors[0],"
                + "   path11Harbor: board.paths[1].harbor?.type ?? null,"
                + "   orientation: board.orientation,"
                + "   centerX: board.hexTiles[0].centerX"
                + " };"
                + "}");

    assertEquals(Boolean.TRUE, result.get("hasTerrainChanges"));
    assertEquals(Boolean.TRUE, result.get("hasTokenChanges"));
    assertEquals(Boolean.FALSE, result.get("hasHarborChanges"));
    assertEquals(Boolean.TRUE, result.get("isModified"));
    assertEquals("HILLS", result.get("t1Terrain"));
    assertEquals(9, requireNumber(result, "t1Token").intValue());
    assertEquals(1, requireNumber(result, "harborCount").intValue());
    assertEquals("WOOD", result.get("path10Harbor"));
    assertEquals(Boolean.TRUE, result.get("path10SameRef"));
    assertNull(result.get("path11Harbor"));
    assertEquals("flat", result.get("orientation"));
    assertEquals(777, requireNumber(result, "centerX").intValue());
  }

  @Test
  void computePoolDiffDetectsExcessMissingAndBalancedItemsAcrossAllCategories() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { computePoolDiff } = await import('/js/board-state.js');"
                + " const noExpected = computePoolDiff({ hexTiles: [], harbors: [] });"
                + " const board = {"
                + "   hexTiles: ["
                + "     { id: 1, terrain: 'FOREST', numberToken: 6 },"
                + "     { id: 2, terrain: 'HILLS', numberToken: 8 },"
                + "     { id: 3, terrain: 'DESERT', numberToken: null }"
                + "   ],"
                + "   harbors: ["
                + "     { id: 1, edgeId: 10, type: 'GENERIC' },"
                + "     { id: 2, edgeId: 11, type: 'WOOD' }"
                + "   ],"
                + "   expectedPools: {"
                + "     terrains: { FOREST: 1, HILLS: 1, DESERT: 1 },"
                + "     numberTokens: { '6': 1, '8': 1 },"
                + "     harbors: { GENERIC: 1, WOOD: 1 }"
                + "   }"
                + " };"
                + " const balanced = computePoolDiff(board);"
                + " board.hexTiles[0].terrain = 'HILLS';"
                + " board.hexTiles[0].numberToken = 8;"
                + " board.harbors[1].type = 'ORE';"
                + " const mismatched = computePoolDiff(board);"
                + " return {"
                + "   noExpectedFlag: noExpected.hasExpectedPools,"
                + "   balancedHasExpected: balanced.hasExpectedPools,"
                + "   balancedHasMismatches: balanced.hasMismatches,"
                + "   balancedTotal: balanced.totalMismatches,"
                + "   mismatchedHasMismatches: mismatched.hasMismatches,"
                + "   mismatchedTotal: mismatched.totalMismatches,"
                + "   forestDelta: mismatched.terrains.get('FOREST').delta,"
                + "   hillsDelta: mismatched.terrains.get('HILLS').delta,"
                + "   token6Delta: mismatched.tokens.get('6').delta,"
                + "   token8Delta: mismatched.tokens.get('8').delta,"
                + "   woodHarborDelta: mismatched.harbors.get('WOOD').delta,"
                + "   oreHarborDelta: mismatched.harbors.get('ORE').delta"
                + " };"
                + "}");

    assertEquals(Boolean.FALSE, result.get("noExpectedFlag"));
    assertEquals(Boolean.TRUE, result.get("balancedHasExpected"));
    assertEquals(Boolean.FALSE, result.get("balancedHasMismatches"));
    assertEquals(0, requireNumber(result, "balancedTotal").intValue());
    assertEquals(Boolean.TRUE, result.get("mismatchedHasMismatches"));
    assertEquals(6, requireNumber(result, "mismatchedTotal").intValue());
    assertEquals(-1, requireNumber(result, "forestDelta").intValue());
    assertEquals(1, requireNumber(result, "hillsDelta").intValue());
    assertEquals(-1, requireNumber(result, "token6Delta").intValue());
    assertEquals(1, requireNumber(result, "token8Delta").intValue());
    assertEquals(-1, requireNumber(result, "woodHarborDelta").intValue());
    assertEquals(1, requireNumber(result, "oreHarborDelta").intValue());
  }

  @Test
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
        evalMap(
            "async () => {"
                + " const { loadThemeFromCss } = await import('/js/theme.js');"
                + " return loadThemeFromCss();"
                + "}");

    assertTrue(
        consoleWarnings.stream().noneMatch(w -> w.contains("Missing CSS color variable")),
        () -> "Unexpected missing CSS color variable warnings: " + consoleWarnings);

    Map<String, Map<String, Object>> terrains = requireNestedMap(theme, "terrains");
    for (String key :
        List.of("FOREST", "PASTURE", "FIELDS", "HILLS", "MOUNTAINS", "DESERT", "SEA")) {
      Map<String, Object> style = requireEntry(terrains, key);
      assertFalse(String.valueOf(style.get("fill")).isBlank(), "Blank fill for " + key);
      assertFalse(String.valueOf(style.get("text")).isBlank(), "Blank text for " + key);
      assertFalse(String.valueOf(style.get("label")).isBlank(), "Blank label for " + key);
    }
    assertEquals("#2d6a4f", requireEntry(terrains, "FOREST").get("fill"));
    assertEquals("#e9d8a6", requireEntry(terrains, "DESERT").get("fill"));

    Map<String, Map<String, Object>> harbors = requireNestedMap(theme, "harbors");
    for (String key : List.of("GENERIC", "WOOD", "SHEEP", "WHEAT", "BRICK", "ORE")) {
      Map<String, Object> style = requireEntry(harbors, key);
      assertFalse(String.valueOf(style.get("fill")).isBlank(), "Blank harbor fill for " + key);
      assertFalse(String.valueOf(style.get("text")).isBlank(), "Blank harbor text for " + key);
      assertFalse(String.valueOf(style.get("ratio")).isBlank(), "Blank harbor ratio for " + key);
      assertFalse(String.valueOf(style.get("label")).isBlank(), "Blank harbor label for " + key);
    }
    assertEquals("3:1", requireEntry(harbors, "GENERIC").get("ratio"));
    assertEquals("2:1", requireEntry(harbors, "WOOD").get("ratio"));

    Map<String, Map<String, Object>> paths = requireNestedMap(theme, "paths");
    for (String key : List.of("INLAND", "COASTAL", "SEA", "RIVER")) {
      Map<String, Object> style = requireEntry(paths, key);
      assertFalse(String.valueOf(style.get("stroke")).isBlank(), "Blank stroke for " + key);
      assertFalse(String.valueOf(style.get("hover")).isBlank(), "Blank hover for " + key);
      assertFalse(String.valueOf(style.get("selected")).isBlank(), "Blank selected for " + key);
      assertTrue(requireNumber(style, "widthFactor").doubleValue() > 0);
    }

    Map<String, Object> boardColors = requireMap(theme, "board");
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
  void touchingHexTilesHelperDeduplicatesAndSortsEndpointAdjacencies() {
    openApp();

    Map<String, Object> result =
        evalMap(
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

    List<?> actualIds = requireList(result, "actualIds");
    List<?> expectedIds = requireList(result, "expectedIds");
    assertFalse(actualIds.isEmpty());
    assertEquals(expectedIds, actualIds);
  }

  @Test
  void normalizeBoardGenerationRestrictionsAndEqualityHandleCaseDuplicatesAndOrder() {
    openApp();

    Map<String, Object> result =
        evalMap(
            "async () => {"
                + " const { normalizeBoardGenerationRestrictions,"
                + "   boardGenerationRestrictionsEqual } = await import('/js/board-state.js');"
                + " return {"
                + "   nullList: normalizeBoardGenerationRestrictions(null),"
                + "   cleaned: normalizeBoardGenerationRestrictions(["
                + "     '  recommended_harbor_placement ',"
                + "     '',"
                + "     'NO_ADJACENT_HARBORS',"
                + "     'RECOMMENDED_HARBOR_PLACEMENT'"
                + "   ]),"
                + "   sameOrderIndependent: boardGenerationRestrictionsEqual("
                + "     ['RECOMMENDED_HARBOR_PLACEMENT', 'NO_ADJACENT_HARBORS'],"
                + "     ['no_adjacent_harbors', 'recommended_harbor_placement']"
                + "   ),"
                + "   different: boardGenerationRestrictionsEqual(['RECOMMENDED_HARBOR_PLACEMENT'], []),"
                + "   bothEmpty: boardGenerationRestrictionsEqual([], null)"
                + " };"
                + "}");

    assertEquals(List.of(), requireList(result, "nullList"));
    assertEquals(
        List.of("NO_ADJACENT_HARBORS", "RECOMMENDED_HARBOR_PLACEMENT"),
        requireList(result, "cleaned"));
    assertEquals(Boolean.TRUE, result.get("sameOrderIndependent"));
    assertEquals(Boolean.FALSE, result.get("different"));
    assertEquals(Boolean.TRUE, result.get("bothEmpty"));
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> evalMap(String expression) {
    return Objects.requireNonNull((Map<String, Object>) page.evaluate(expression));
  }

  @SuppressWarnings("unchecked")
  private Map<String, Map<String, Object>> evalNestedMap(String expression) {
    return Objects.requireNonNull((Map<String, Map<String, Object>>) page.evaluate(expression));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> requireMap(Map<String, Object> parent, String key) {
    return Objects.requireNonNull((Map<String, Object>) parent.get(key), "Missing map: " + key);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Map<String, Object>> requireNestedMap(
      Map<String, Object> parent, String key) {
    return Objects.requireNonNull(
        (Map<String, Map<String, Object>>) parent.get(key), "Missing nested map: " + key);
  }

  private static Map<String, Object> requireEntry(
      Map<String, Map<String, Object>> parent, String key) {
    return Objects.requireNonNull(parent.get(key), "Missing entry: " + key);
  }

  private static Number requireNumber(Map<String, Object> map, String key) {
    return Objects.requireNonNull((Number) map.get(key), "Missing number: " + key);
  }

  private static List<?> requireList(Map<String, Object> map, String key) {
    return Objects.requireNonNull((List<?>) map.get(key), "Missing list: " + key);
  }
}
