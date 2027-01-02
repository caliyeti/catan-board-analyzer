package com.caliyeti.catanboardanalyzer.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.BoundingBox;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;

/**
 * End-to-end Playwright browser tests covering initial board load, scenario/orientation/shuffle
 * controls, real {@code <canvas>} hit-testing, sidebar editing palettes, and mobile drawer toggle.
 */
class BoardUiFlowTest extends AbstractPlaywrightUiTest {

  private static final String DEFAULT_INFO_PROMPT =
      "Click a Harbor, Intersection, Path, HexTile to inspect or edit";

  @Test
  void initialBoardLoadsDefaultCatan34ScenarioAndRendersCanvas() {
    openApp();

    assertEquals("best-fit", page.locator("#orientation-select").inputValue());
    assertEquals("catan-3-4", page.locator("#scenario-select").inputValue());
    assertEquals(DEFAULT_INFO_PROMPT, textOf("#selected-tile-info"));

    String statusText = textOf("#status-text");
    assertTrue(statusText.contains("Seed:"), "Status should display seed: " + statusText);
    assertTrue(
        statusText.contains("19 HexTiles, 72 paths"),
        "Default catan-3-4 counts missing: " + statusText);
    assertTrue(
        statusText.contains("Best Fit (Pointy-Top)"),
        "Desktop landscape Best Fit should resolve to Pointy-Top: " + statusText);

    Map<String, Object> canvasStats =
        evalMap(
            "() => {"
                + " const canvas = document.getElementById('board');"
                + " const ctx = canvas.getContext('2d');"
                + " const data = ctx.getImageData(0, 0, canvas.width, canvas.height).data;"
                + " let nonEmptyPixels = 0;"
                + " for (let i = 3; i < data.length; i += 4) {"
                + "   if (data[i] > 0) { nonEmptyPixels++; break; }"
                + " }"
                + " return {"
                + "   width: canvas.width,"
                + "   height: canvas.height,"
                + "   hasRenderedPixels: nonEmptyPixels > 0"
                + " };"
                + "}");

    assertTrue(requireNumber(canvasStats, "width").intValue() > 0);
    assertTrue(requireNumber(canvasStats, "height").intValue() > 0);
    assertEquals(Boolean.TRUE, canvasStats.get("hasRenderedPixels"));
  }

  @Test
  void switchingScenarioOrientationAndShufflingUpdatesBoard() {
    openApp();

    // Selecting a different scenario must NOT generate a new board until clicking Generate New Board
    String initialSeed = extractSeedLabel(textOf("#status-text"));
    List<String> boardRequests = new ArrayList<>();
    page.onRequest(
        req -> {
          if (req.url().contains("/api/board")) {
            boardRequests.add(req.url());
          }
        });

    page.selectOption("#scenario-select", "catan-5-6");
    page.waitForTimeout(150);
    assertTrue(
        boardRequests.isEmpty(),
        () -> "Changing scenario alone should not trigger /api/board requests: " + boardRequests);
    assertTrue(
        textOf("#status-text").contains("19 HexTiles, 72 paths"),
        "Current catan-3-4 board should stay rendered until Generate New Board is clicked");
    assertEquals(initialSeed, extractSeedLabel(textOf("#status-text")));

    // Changing orientation while catan-5-6 is staged keeps the active catan-3-4 board & seed
    assertTrue(hasPointyTopAlignment(), "Initial board should use pointy-top hex alignment");

    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.url().contains("scenario=catan-3-4")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "flat"));
    page.waitForFunction(
        "async () => {"
            + " const { getBoardHexTiles, getHexVertices } ="
            + "   await import('/js/board-state.js');"
            + " const tile = getBoardHexTiles()[0];"
            + " if (!tile) return false;"
            + " return getHexVertices(tile).some((v) => Math.abs(v.y - tile.centerY) < 1.0);"
            + "}");
    assertFalse(hasPointyTopAlignment(), "Flat-top hexes should not have pointy-top alignment");
    assertTrue(
        textOf("#status-text").contains("19 HexTiles, 72 paths"),
        "Orientation change must not apply uncommitted scenario selection");
    assertEquals(initialSeed, extractSeedLabel(textOf("#status-text")));

    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=pointy")
                && resp.url().contains("scenario=catan-3-4")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "pointy"));
    page.waitForFunction(
        "async () => {"
            + " const { getBoardHexTiles, getHexVertices } ="
            + "   await import('/js/board-state.js');"
            + " const tile = getBoardHexTiles()[0];"
            + " if (!tile) return false;"
            + " return getHexVertices(tile).some((v) => Math.abs(v.x - tile.centerX) < 1.0);"
            + "}");
    assertTrue(hasPointyTopAlignment(), "Switching back should restore pointy-top alignment");

    // Clicking Generate New Board commits the staged catan-5-6 scenario with a fresh seed
    page.waitForTimeout(5);
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("scenario=catan-5-6")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '')"
            + ".includes('30 HexTiles, 109 paths')");
    String seed56 = extractSeedLabel(textOf("#status-text"));
    assertNotEquals(initialSeed, seed56, "Generate New Board should generate a new seed");

    // Switch back to catan-3-4 and click Generate New Board
    page.selectOption("#scenario-select", "catan-3-4");
    page.waitForTimeout(5);
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("scenario=catan-3-4")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '')"
            + ".includes('19 HexTiles, 72 paths')");
    String seed34 = extractSeedLabel(textOf("#status-text"));
    assertNotEquals(seed56, seed34, "Generate New Board should generate a new seed");
  }

  @Test
  void clickingHexTileHarborIntersectionAndPathUpdatesInspectorAndPalette() {
    openApp();

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors, getBoardIntersections,"
                + "   getBoardPaths, getPathEndpoints } = await import('/js/board-state.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const hex = getBoardHexTiles().find((t) => t.numberToken != null);"
                + " const harbor = getBoardHarbors()[0];"
                + " const intersection = getBoardIntersections()[0];"
                + " const harborPath = getBoardPaths().find((p) => p.id === harbor.edgeId);"
                + " const hpEnds = getPathEndpoints(harborPath);"
                + " const inlandPath = getBoardPaths().find((p) => p.type === 'INLAND');"
                + " const ipEnds = getPathEndpoints(inlandPath);"
                + " return {"
                + "   hex: { id: hex.id, terrain: hex.terrain, token: hex.numberToken,"
                + "     x: rect.left + hex.centerX, y: rect.top + hex.centerY },"
                + "   harbor: { id: harbor.id, type: harbor.type, edgeId: harbor.edgeId,"
                + "     x: rect.left + harbor._screenX, y: rect.top + harbor._screenY },"
                + "   intersection: { id: intersection.id,"
                + "     x: rect.left + intersection.x, y: rect.top + intersection.y },"
                + "   harborPath: { id: harborPath.id, harborType: harbor.type,"
                + "     x: rect.left + (hpEnds.start.x + hpEnds.end.x) / 2,"
                + "     y: rect.top + (hpEnds.start.y + hpEnds.end.y) / 2 },"
                + "   inlandPath: { id: inlandPath.id,"
                + "     x: rect.left + (ipEnds.start.x + ipEnds.end.x) / 2,"
                + "     y: rect.top + (ipEnds.start.y + ipEnds.end.y) / 2 }"
                + " };"
                + "}");

    // 1. Click HexTile -> activates matching terrain & token buttons, never harbor buttons (#55)
    Map<String, Object> hex = requireMap(targets, "hex");
    clickPoint(hex);
    String hexInfo = textOf("#selected-tile-info");
    assertTrue(
        hexInfo.startsWith(
            "HexTile #"
                + hex.get("id")
                + " "
                + hex.get("terrain")
                + " (Token "
                + hex.get("token")
                + ")"),
        "Unexpected HexTile info: " + hexInfo);
    assertEquals(List.of(hex.get("terrain")), activeDatasetValues(".terrain-btn", "terrain"));
    assertEquals(
        List.of(String.valueOf(hex.get("token"))), activeDatasetValues(".token-btn", "token"));
    assertTrue(
        activeDatasetValues(".harbor-btn", "harbor").isEmpty(),
        "HexTile selection must not activate any Change Harbor button");

    // 2. Click Harbor -> activates matching harbor button and lists Path, Intersections, HexTiles
    Map<String, Object> harbor = requireMap(targets, "harbor");
    clickPoint(harbor);
    String harborInfo = textOf("#selected-tile-info");
    assertTrue(
        harborInfo.startsWith(
            "Harbor #"
                + harbor.get("id")
                + " "
                + harbor.get("type")
                + " | Path #"
                + harbor.get("edgeId")),
        "Unexpected Harbor info: " + harborInfo);
    assertTrue(harborInfo.contains("Intersections ["));
    assertTrue(harborInfo.contains("HexTiles ["));
    assertEquals(List.of(harbor.get("type")), activeDatasetValues(".harbor-btn", "harbor"));
    assertTrue(activeDatasetValues(".terrain-btn", "terrain").isEmpty());
    assertTrue(activeDatasetValues(".token-btn", "token").isEmpty());

    // 3. Click Intersection -> shows adjacent HexTiles and Paths, no active palette buttons
    Map<String, Object> intersection = requireMap(targets, "intersection");
    clickPoint(intersection);
    String intersectionInfo = textOf("#selected-tile-info");
    assertTrue(
        intersectionInfo.startsWith("Intersection #" + intersection.get("id") + " | HexTiles ["),
        "Unexpected Intersection info: " + intersectionInfo);
    assertTrue(intersectionInfo.contains("Paths ["));
    assertTrue(activeDatasetValues(".terrain-btn", "terrain").isEmpty());
    assertTrue(activeDatasetValues(".token-btn", "token").isEmpty());
    assertTrue(activeDatasetValues(".harbor-btn", "harbor").isEmpty());

    // 4. Click COASTAL Path with harbor -> highlights linked harbor button
    Map<String, Object> harborPath = requireMap(targets, "harborPath");
    clickPoint(harborPath);
    String coastalPathInfo = textOf("#selected-tile-info");
    assertTrue(
        coastalPathInfo.startsWith("Path #" + harborPath.get("id") + " COASTAL | HexTiles ["),
        "Unexpected coastal Path info: " + coastalPathInfo);
    assertTrue(coastalPathInfo.contains("Harbor: #"));
    assertEquals(
        List.of(harborPath.get("harborType")), activeDatasetValues(".harbor-btn", "harbor"));

    // 5. Click INLAND Path -> shows path info, then second click toggles selection off
    Map<String, Object> inlandPath = requireMap(targets, "inlandPath");
    clickPoint(inlandPath);
    String inlandPathInfo = textOf("#selected-tile-info");
    assertTrue(
        inlandPathInfo.startsWith("Path #" + inlandPath.get("id") + " INLAND | HexTiles ["),
        "Unexpected inland Path info: " + inlandPathInfo);
    assertTrue(activeDatasetValues(".harbor-btn", "harbor").isEmpty());

    clickPoint(inlandPath);
    assertEquals(DEFAULT_INFO_PROMPT, textOf("#selected-tile-info"));
  }

  @Test
  void editingTerrainAndNumberTokenViaSidebarButtonsUpdatesSelectedHexTile() {
    openApp();

    Map<String, Object> hex =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles } = await import('/js/board-state.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const tile = getBoardHexTiles().find((t) => t.terrain !== 'DESERT');"
                + " return {"
                + "   id: tile.id,"
                + "   terrain: tile.terrain,"
                + "   x: rect.left + tile.centerX,"
                + "   y: rect.top + tile.centerY"
                + " };"
                + "}");

    clickPoint(hex);

    String targetTerrain = "MOUNTAINS".equals(hex.get("terrain")) ? "FOREST" : "MOUNTAINS";
    page.locator(".terrain-btn[data-terrain='" + targetTerrain + "']").click();
    assertTrue(textOf("#selected-tile-info").startsWith("HexTile #" + hex.get("id") + " " + targetTerrain));
    assertEquals(List.of(targetTerrain), activeDatasetValues(".terrain-btn", "terrain"));

    page.locator(".token-btn[data-token='8']").click();
    assertTrue(textOf("#selected-tile-info").contains("(Token 8)"));
    assertEquals(List.of("8"), activeDatasetValues(".token-btn", "token"));

    page.locator(".token-btn[data-token='clear']").click();
    assertTrue(textOf("#selected-tile-info").contains("(No Token)"));
    assertEquals(List.of("clear"), activeDatasetValues(".token-btn", "token"));

    // Setting terrain to DESERT automatically removes any number token
    page.locator(".token-btn[data-token='6']").click();
    assertTrue(textOf("#selected-tile-info").contains("(Token 6)"));

    page.locator(".terrain-btn[data-terrain='DESERT']").click();
    assertTrue(
        textOf("#selected-tile-info")
            .startsWith("HexTile #" + hex.get("id") + " DESERT (No Token)"));
    assertEquals(List.of("DESERT"), activeDatasetValues(".terrain-btn", "terrain"));
    assertEquals(List.of("clear"), activeDatasetValues(".token-btn", "token"));
  }

  @Test
  void editingRemovingAndAddingHarborViaSidebarButtons() {
    openApp();

    Map<String, Object> target =
        evalMap(
            "async () => {"
                + " const { getBoardHarbors, getBoardPaths, getPathEndpoints } ="
                + "   await import('/js/board-state.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const harbor = getBoardHarbors()[0];"
                + " const path = getBoardPaths().find((p) => p.id === harbor.edgeId);"
                + " const ends = getPathEndpoints(path);"
                + " return {"
                + "   harborCount: getBoardHarbors().length,"
                + "   harborId: harbor.id,"
                + "   harborType: harbor.type,"
                + "   edgeId: harbor.edgeId,"
                + "   x: rect.left + harbor._screenX,"
                + "   y: rect.top + harbor._screenY,"
                + "   pathX: rect.left + (ends.start.x + ends.end.x) / 2,"
                + "   pathY: rect.top + (ends.start.y + ends.end.y) / 2"
                + " };"
                + "}");

    int initialCount = requireNumber(target, "harborCount").intValue();
    assertEquals(9, initialCount);

    // 1. Select existing harbor and change its type
    clickPoint(target);
    Locator harborSummary = page.locator("#modify-harbor-summary");
    Locator removeHarborBtn = page.locator(".harbor-btn[data-harbor='NONE']");
    assertEquals("Modify Harbor", textOf(harborSummary).trim());
    assertFalse(removeHarborBtn.isDisabled());

    String updatedType = "WOOD".equals(target.get("harborType")) ? "ORE" : "WOOD";
    page.locator(".harbor-btn[data-harbor='" + updatedType + "']").click();
    assertTrue(
        textOf("#selected-tile-info")
            .startsWith("Harbor #" + target.get("harborId") + " " + updatedType));
    assertEquals(List.of(updatedType), activeDatasetValues(".harbor-btn", "harbor"));

    // 2. Removing the selected harbor keeps its COASTAL path selected, switches to "Add Harbor",
    //    and disables the Remove button
    removeHarborBtn.click();
    assertEquals(initialCount - 1, getCurrentHarborCount());
    assertTrue(
        textOf("#selected-tile-info").startsWith("Path #" + target.get("edgeId") + " COASTAL"),
        "Removing a harbor should select its coastal edge");
    assertEquals("Add Harbor", textOf(harborSummary).trim());
    assertTrue(removeHarborBtn.isDisabled());

    // 3. Adding a new WHEAT harbor onto that selected coastal path switches back to "Modify Harbor"
    //    and re-enables Remove
    page.locator(".harbor-btn[data-harbor='WHEAT']").click();
    assertEquals(initialCount, getCurrentHarborCount());
    String recreatedInfo = textOf("#selected-tile-info");
    assertTrue(
        recreatedInfo.contains("WHEAT | Path #" + target.get("edgeId")),
        "Recreated harbor info mismatch: " + recreatedInfo);
    assertEquals(List.of("WHEAT"), activeDatasetValues(".harbor-btn", "harbor"));
    assertEquals("Modify Harbor", textOf(harborSummary).trim());
    assertFalse(removeHarborBtn.isDisabled());
  }

  @Test
  void mobileViewportTogglesSidebarMenuDrawer() {
    openAppWithViewport(390, 844);

    Locator menuToggle = page.locator("#menu-toggle");
    Locator sidebar = page.locator("#sidebar");

    assertTrue(menuToggle.isVisible());
    assertEquals("false", menuToggle.getAttribute("aria-expanded"));
    assertEquals("☰ Menu", textOf(menuToggle).trim());
    assertFalse(sidebar.isVisible());

    // Open drawer via toggle button
    menuToggle.click();
    assertTrue(sidebar.isVisible());
    assertEquals("true", menuToggle.getAttribute("aria-expanded"));
    assertEquals("✕ Close", textOf(menuToggle).trim());

    // Close drawer via Escape key
    page.keyboard().press("Escape");
    assertFalse(sidebar.isVisible());
    assertEquals("false", menuToggle.getAttribute("aria-expanded"));
    assertEquals("☰ Menu", textOf(menuToggle).trim());

    // Reopen and close via toggle button
    menuToggle.click();
    assertTrue(sidebar.isVisible());
    menuToggle.click();
    assertFalse(sidebar.isVisible());
    assertEquals("false", menuToggle.getAttribute("aria-expanded"));
  }

  @Test
  void brandingIconsAndWebManifestLoadWithoutNotFoundErrors() {
    List<String> failedResponses = new ArrayList<>();
    page.onResponse(
        response -> {
          if (response.status() >= 400) {
            failedResponses.add(response.status() + " " + response.url());
          }
        });

    openApp();

    // Verify <head> metadata, SEO tags, and link tags
    assertEquals("YetiHex — Fair boards, smarter starts | Hex Board Generator", page.title());
    assertEquals(
        "https://hex.caliyeti.com/",
        page.locator("head link[rel='canonical']").getAttribute("href"));
    assertEquals(
        "YetiHex is a free, unofficial fan-made board generator for CATAN.",
        page.locator("head meta[name='description']").getAttribute("content"));
    assertEquals(
        "#0f172a", page.locator("head meta[name='theme-color']").getAttribute("content"));
    assertEquals(
        "favicon.ico", page.locator("head link[rel='icon'][sizes='any']").getAttribute("href"));
    assertEquals(
        "images/favicon.svg",
        page.locator("head link[rel='icon'][type='image/svg+xml']").getAttribute("href"));
    assertEquals(
        "images/apple-touch-icon.png",
        page.locator("head link[rel='apple-touch-icon']").getAttribute("href"));
    assertEquals(
        "site.webmanifest", page.locator("head link[rel='manifest']").getAttribute("href"));

    // Verify visible YetiHex branding and non-affiliation disclaimer footer
    assertEquals("YetiHex", textOf("#sidebar .brand-name").trim());
    assertEquals("Fair boards, smarter starts", textOf("#sidebar .brand-tagline").trim());
    Locator footer = page.locator("#sidebar .sidebar-footer");
    assertTrue(footer.isVisible());
    assertTrue(
        textOf(footer)
            .contains(
                "Unofficial fan tool by CaliYeti. Not affiliated with or endorsed by CATAN GmbH. CATAN is a trademark of its owner."));

    // Verify every branding & SEO endpoint returns HTTP 200
    Map<String, Object> assetStatuses =
        evalMap(
            "async () => {"
                + " const paths = ["
                + "   '/favicon.ico',"
                + "   '/images/favicon.svg',"
                + "   '/images/apple-touch-icon.png',"
                + "   '/images/icon-192.png',"
                + "   '/images/icon-512.png',"
                + "   '/images/og-preview.png',"
                + "   '/site.webmanifest',"
                + "   '/robots.txt',"
                + "   '/sitemap.xml'"
                + " ];"
                + " const results = {};"
                + " for (const p of paths) {"
                + "   const resp = await fetch(p);"
                + "   results[p] = resp.status;"
                + " }"
                + " return results;"
                + "}");
    assetStatuses.forEach(
        (path, status) ->
            assertEquals(
                200,
                Objects.requireNonNull((Number) status).intValue(),
                "Expected HTTP 200 for " + path));

    // Verify desktop sidebar brand icon renders cleanly
    Locator sidebarIcon = page.locator("#sidebar .sidebar-title .brand-icon");
    assertTrue(sidebarIcon.isVisible());
    assertEquals(
        Boolean.TRUE, sidebarIcon.evaluate("img => img.complete && img.naturalWidth > 0"));

    // Verify mobile header brand icon renders cleanly on mobile viewport
    page.setViewportSize(390, 844);
    Locator mobileIcon = page.locator("#mobile-header .brand-title .brand-icon");
    assertTrue(mobileIcon.isVisible());
    assertEquals(
        Boolean.TRUE, mobileIcon.evaluate("img => img.complete && img.naturalWidth > 0"));

    assertTrue(
        failedResponses.isEmpty(),
        () -> "Unexpected HTTP >= 400 responses during load: " + String.join(", ", failedResponses));
  }

  @Test
  void sidebarGroupsScenarioAndGenerateNewBoardAboveStandaloneOrientation() {
    openApp();
    assertSidebarControlGroupingAndOrder();

    // Verify the same grouping and vertical ordering inside the mobile sidebar drawer
    openAppWithViewport(390, 844);
    page.locator("#menu-toggle").click();
    assertTrue(page.locator("#sidebar").isVisible());
    assertSidebarControlGroupingAndOrder();
  }

  private void assertSidebarControlGroupingAndOrder() {
    Locator generationGroup = page.locator("#board-generation-group");
    Locator orientationGroup = page.locator("#orientation-group");

    assertTrue(generationGroup.isVisible());
    assertTrue(orientationGroup.isVisible());

    assertEquals(1, generationGroup.locator("#scenario-select").count());
    assertEquals(1, generationGroup.locator("#shuffle-btn").count());
    assertEquals(0, generationGroup.locator("#orientation-select").count());
    assertEquals(1, orientationGroup.locator("#orientation-select").count());
    assertEquals("Generate New Board", textOf("#shuffle-btn").trim());

    BoundingBox generationBox = generationGroup.boundingBox();
    BoundingBox orientationBox = orientationGroup.boundingBox();
    assertNotNull(generationBox, "Board generation group should have a rendered bounding box");
    assertNotNull(orientationBox, "Orientation group should have a rendered bounding box");
    assertTrue(
        orientationBox.y >= generationBox.y + generationBox.height,
        "Orientation control should render below the board generation group");
  }

  @Test
  void bestFitOrientationAutoSwitchesOnViewportResizeAndExplicitSelectionLocksOrientation() {
    // 1. Desktop landscape defaults to Best Fit -> Pointy-Top for catan-3-4
    openApp();
    assertEquals("best-fit", page.locator("#orientation-select").inputValue());
    assertTrue(hasPointyTopAlignment(), "Desktop landscape Best Fit should render pointy-top");
    assertTrue(
        textOf("#status-text").contains("Best Fit (Pointy-Top)"),
        "Status should show Best Fit (Pointy-Top)");

    // 2. Resizing to mobile portrait automatically flips Best Fit -> Flat-Top
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.status() == 200,
        () -> page.setViewportSize(390, 844));
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '')"
            + ".includes('Best Fit (Flat-Top)')");
    assertFalse(hasPointyTopAlignment(), "Portrait Best Fit should render flat-top");

    // 3. Explicitly selecting Pointy-Top in portrait locks orientation and hides Best Fit label
    page.locator("#menu-toggle").click();
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=pointy")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "pointy"));
    page.waitForFunction(
        "() => !(document.getElementById('status-text')?.textContent || '')"
            + ".includes('Best Fit')");
    assertTrue(hasPointyTopAlignment(), "Explicit Pointy-Top should override portrait viewport");

    // 4. Switching back to Best Fit in portrait immediately resolves back to Flat-Top
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "best-fit"));
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '')"
            + ".includes('Best Fit (Flat-Top)')");
    assertFalse(hasPointyTopAlignment(), "Restoring Best Fit in portrait should render flat-top");
  }

  @Test
  void seedInputReproducesNumericAndNamedBoardsValidatesLengthAndClearsToRandom() {
    openApp();

    Locator seedInput = page.locator("#seed-input");
    Locator seedClearBtn = page.locator("#seed-clear-btn");
    Locator seedError = page.locator("#seed-error");
    Locator activeSeedValue = page.locator("#active-seed-value");

    assertEquals("", seedInput.inputValue());
    assertFalse(seedClearBtn.isVisible());
    assertFalse(seedError.isVisible());

    // 1. Enter a named text seed (with spaces & punctuation) and submit via Enter key
    seedInput.fill("friday night #1");
    assertTrue(seedClearBtn.isVisible());
    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> seedInput.press("Enter"));
    page.waitForFunction(
        "() => document.getElementById('active-seed-value')?.textContent === 'friday night #1'");
    assertEquals(
        "friday night #1",
        page.evaluate("() => new URLSearchParams(window.location.search).get('seed')"));
    String namedSignature = getBoardTileSignature();

    // 2. Generate a numeric board, then reproduce the exact named board via button click
    seedInput.fill("12345");
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("seed=12345")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => document.getElementById('active-seed-value')?.textContent === '12345'");
    assertNotEquals(namedSignature, getBoardTileSignature());

    seedInput.fill("  friday night #1  ");
    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => document.getElementById('active-seed-value')?.textContent === 'friday night #1'");
    assertEquals(
        namedSignature,
        getBoardTileSignature(),
        "Re-entering the same named seed should reproduce the exact board layout");

    // 3. Over-length seed (> 128 chars) shows inline error and sends ZERO /api/board requests
    List<String> invalidRequests = new ArrayList<>();
    page.onRequest(
        req -> {
          if (req.url().contains("/api/board")) {
            invalidRequests.add(req.url());
          }
        });
    seedInput.fill("x".repeat(129));
    page.locator("#shuffle-btn").click();
    page.waitForTimeout(120);
    assertTrue(
        invalidRequests.isEmpty(),
        () -> "Over-length seed must not trigger /api/board requests: " + invalidRequests);
    assertTrue(seedError.isVisible());
    assertEquals("true", seedInput.getAttribute("aria-invalid"));
    assertEquals("friday night #1", textOf(activeSeedValue));

    // 4. Clearing seed input via X button clears error and returns to random generation
    seedClearBtn.click();
    assertEquals("", seedInput.inputValue());
    assertFalse(seedClearBtn.isVisible());
    assertFalse(seedError.isVisible());

    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => document.getElementById('active-seed-value')?.textContent !== 'friday night #1'");
    assertNotEquals("friday night #1", textOf(activeSeedValue));
  }

  @Test
  void urlQueryParamsLoadSharedScenarioAndNamedSeedOnPageLoad() {
    page.navigate(baseUrl() + "/?scenario=catan-5-6&seed=game%20night");
    waitForBoardReady();

    assertEquals("catan-5-6", page.locator("#scenario-select").inputValue());
    assertEquals("", page.locator("#seed-input").inputValue());
    assertEquals("game night", textOf("#active-seed-value"));

    String statusText = textOf("#status-text");
    assertTrue(
        statusText.contains("Seed: game night"), "Status should reflect URL seed: " + statusText);
    assertTrue(
        statusText.contains("30 HexTiles, 109 paths"),
        "Status should reflect URL scenario catan-5-6: " + statusText);

    // Clicking Generate New Board with blank seed input generates a fresh random catan-5-6 board
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("scenario=catan-5-6")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => document.getElementById('active-seed-value')?.textContent !== 'game night'");
    assertNotEquals("game night", textOf("#active-seed-value"));
  }

  @Test
  void unseededLoadAndBlankShuffleOmitSeedQueryParamAndAdoptBackendSeed() {
    List<String> initialRequests = new ArrayList<>();
    page.onRequest(
        req -> {
          if (req.url().contains("/api/board")) {
            initialRequests.add(req.url());
          }
        });

    // 1. Initial load without ?seed= must omit the seed query param on GET /api/board
    openApp();
    assertFalse(initialRequests.isEmpty(), "Expected at least one initial /api/board request");
    for (String reqUrl : initialRequests) {
      assertFalse(
          reqUrl.contains("seed="),
          () -> "Initial unseeded /api/board request must omit seed param: " + reqUrl);
    }

    String initialSeed = textOf("#active-seed-value").trim();
    assertFalse(initialSeed.isBlank(), "Backend should return a non-blank generated seed");
    assertEquals(
        initialSeed,
        page.evaluate("async () => (await import('/js/board-state.js')).state.seed"),
        "Frontend state.seed should adopt the backend-generated seed");
    assertEquals(
        initialSeed,
        page.evaluate("() => new URLSearchParams(window.location.search).get('seed')"),
        "Browser URL should sync to the backend-generated seed");
    String initialSignature = getBoardTileSignature();

    // 2. Orientation change and viewport resize must reuse the adopted backend seed
    String encodedInitialSeed = URLEncoder.encode(initialSeed, StandardCharsets.UTF_8);
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.url().contains("seed=" + encodedInitialSeed)
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "flat"));
    assertEquals(initialSeed, textOf("#active-seed-value").trim());
    assertEquals(initialSignature, getBoardTileSignature());

    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("seed=" + encodedInitialSeed)
                && resp.status() == 200,
        () -> page.setViewportSize(1024, 720));
    assertEquals(initialSeed, textOf("#active-seed-value").trim());
    assertEquals(initialSignature, getBoardTileSignature());

    // 3. Clicking Generate New Board with blank #seed-input must omit seed and adopt the new one
    assertEquals("", page.locator("#seed-input").inputValue());
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && !resp.url().contains("seed=")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "prevSeed => document.getElementById('active-seed-value')?.textContent?.trim() !== prevSeed",
        initialSeed);

    String shuffledSeed = textOf("#active-seed-value").trim();
    assertFalse(shuffledSeed.isBlank());
    assertNotEquals(initialSeed, shuffledSeed);
    assertEquals(
        shuffledSeed,
        page.evaluate("async () => (await import('/js/board-state.js')).state.seed"));
    String shuffledSignature = getBoardTileSignature();

    // Subsequent orientation change preserves the newly adopted backend seed
    String encodedShuffledSeed = URLEncoder.encode(shuffledSeed, StandardCharsets.UTF_8);
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=pointy")
                && resp.url().contains("seed=" + encodedShuffledSeed)
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "pointy"));
    assertEquals(shuffledSeed, textOf("#active-seed-value").trim());
    assertEquals(shuffledSignature, getBoardTileSignature());
  }

  @Test
  void numberDiscPipsRenderOnCanvasAndInspectorUpdatesLivePipTotals() {
    page.navigate(baseUrl() + "/?scenario=catan-3-4&seed=42");
    waitForBoardReady();

    // 1. Verify high-probability (6/8) red pips and normal dark pips actually render on <canvas>
    //    in both pointy-top and flat-top orientations
    assertCanvasPipsRenderedWithExpectedColors();

    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "flat"));
    page.waitForFunction(
        "async () => {"
            + " const { getBoardHexTiles, getHexVertices } = await import('/js/board-state.js');"
            + " const tile = getBoardHexTiles()[0];"
            + " return tile && getHexVertices(tile).some((v) => Math.abs(v.y - tile.centerY) < 1.0);"
            + "}");
    assertCanvasPipsRenderedWithExpectedColors();

    // 2. Select a numbered hex tile and verify live pip/odds updates as tokens & terrains change
    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { state, getBoardHexTiles, getBoardIntersections } ="
                + "   await import('/js/board-state.js');"
                + " const { getPipsForNumber } = await import('/js/geometry.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const tile = getBoardHexTiles().find((t) => t.numberToken === 5);"
                + " const intersection = getBoardIntersections().find("
                + "   (i) => (i.adjacentHexTileIds || []).includes(tile.id)"
                + "     && i.adjacentHexTileIds.length === 3"
                + " );"
                + " const baselineIntPips = intersection.adjacentHexTileIds.reduce("
                + "   (sum, id) => sum + getPipsForNumber(state.hexTileMap.get(id)?.numberToken),"
                + "   0"
                + " );"
                + " return {"
                + "   tile: { id: tile.id, x: rect.left + tile.centerX, y: rect.top + tile.centerY },"
                + "   intersection: {"
                + "     id: intersection.id,"
                + "     x: rect.left + intersection.x,"
                + "     y: rect.top + intersection.y,"
                + "     baselinePips: baselineIntPips"
                + "   }"
                + " };"
                + "}");

    Map<String, Object> tileTarget = requireMap(targets, "tile");
    Map<String, Object> intTarget = requireMap(targets, "intersection");
    int baselineIntPips = requireNumber(intTarget, "baselinePips").intValue();

    // Token 5 -> 4 pips (4/36)
    clickPoint(tileTarget);
    assertTrue(
        textOf("#selected-tile-info").contains("Pips: 4 (4/36)"),
        "Expected 4 pips for token 5: " + textOf("#selected-tile-info"));

    // Edit token to 8 -> 5 pips (5/36)
    page.locator(".token-btn[data-token='8']").click();
    assertTrue(
        textOf("#selected-tile-info").contains("Pips: 5 (5/36)"),
        "Expected 5 pips after changing token to 8: " + textOf("#selected-tile-info"));

    // Edit token to 2 -> 1 pip (1/36)
    page.locator(".token-btn[data-token='2']").click();
    assertTrue(
        textOf("#selected-tile-info").contains("Pips: 1 (1/36)"),
        "Expected 1 pip after changing token to 2: " + textOf("#selected-tile-info"));

    // Select adjacent intersection -> live total pips reflects the edit (delta = 1 - 4 = -3)
    int expectedEditedIntPips = baselineIntPips - 3;
    clickPoint(intTarget);
    assertTrue(
        textOf("#selected-tile-info")
            .contains("Total Pips: " + expectedEditedIntPips + " (" + expectedEditedIntPips + "/36)"),
        "Expected edited intersection total pips: " + textOf("#selected-tile-info"));

    // Changing the hex tile to DESERT sets its pips to 0 (0/36) and updates the intersection total
    clickPoint(tileTarget);
    page.locator(".terrain-btn[data-terrain='DESERT']").click();
    assertTrue(
        textOf("#selected-tile-info").contains("Pips: 0 (0/36)"),
        "Expected 0 pips for DESERT tile: " + textOf("#selected-tile-info"));

    int expectedDesertIntPips = baselineIntPips - 4;
    clickPoint(intTarget);
    assertTrue(
        textOf("#selected-tile-info")
            .contains("Total Pips: " + expectedDesertIntPips + " (" + expectedDesertIntPips + "/36)"),
        "Expected intersection total pips after DESERT edit: " + textOf("#selected-tile-info"));

    // Resetting the board while intersection stays selected restores its original Total Pips live
    page.locator("#reset-board-btn").click();
    assertTrue(
        textOf("#selected-tile-info")
            .contains("Total Pips: " + baselineIntPips + " (" + baselineIntPips + "/36)"),
        "Expected restored intersection total pips: " + textOf("#selected-tile-info"));

    // 3. Mobile viewport renders pips cleanly at smaller hexRadius
    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> page.setViewportSize(390, 844));
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '').includes('390×')");
    assertCanvasPipsRenderedWithExpectedColors();
  }

  private void assertCanvasPipsRenderedWithExpectedColors() {
    Map<String, Object> pipPixels =
        evalMap(
            "async () => {"
                + " const { state, getBoardHexTiles } = await import('/js/board-state.js');"
                + " const { getNumberDiscLayout } = await import('/js/geometry.js');"
                + " const canvas = document.getElementById('board');"
                + " const ctx = canvas.getContext('2d');"
                + " const dpr = window.devicePixelRatio || 1;"
                + " const radius = state.boardData.hexRadius ?? state.boardData.radius;"
                + " const sampleRgb = (pt) => {"
                + "   const x = Math.round(pt.x * dpr);"
                + "   const y = Math.round(pt.y * dpr);"
                + "   const d = ctx.getImageData(x, y, 1, 1).data;"
                + "   return { r: d[0], g: d[1], b: d[2] };"
                + " };"
                + " const redTile = getBoardHexTiles().find((t) => t.numberToken === 6 || t.numberToken === 8);"
                + " const normalTile = getBoardHexTiles().find((t) => t.numberToken === 2 || t.numberToken === 12);"
                + " const redDisc = getNumberDiscLayout(redTile.centerX, redTile.centerY, radius, redTile.numberToken);"
                + " const normalDisc = getNumberDiscLayout(normalTile.centerX, normalTile.centerY, radius, normalTile.numberToken);"
                + " const allRedPipsColored = redDisc.pipPoints.every((pt) => {"
                + "   const c = sampleRgb(pt);"
                + "   return c.r > 160 && c.r > c.g + 60 && c.r > c.b + 60;"
                + " });"
                + " const allNormalPipsDark = normalDisc.pipPoints.every((pt) => {"
                + "   const c = sampleRgb(pt);"
                + "   return c.r < 120 && c.g < 120 && c.b < 140;"
                + " });"
                + " return {"
                + "   redPipCount: redDisc.pipPoints.length,"
                + "   normalPipCount: normalDisc.pipPoints.length,"
                + "   allRedPipsColored,"
                + "   allNormalPipsDark"
                + " };"
                + "}");

    assertEquals(5, requireNumber(pipPixels, "redPipCount").intValue());
    assertEquals(1, requireNumber(pipPixels, "normalPipCount").intValue());
    assertEquals(
        Boolean.TRUE,
        pipPixels.get("allRedPipsColored"),
        "All 5 pips on 6/8 number discs should render in high-probability red");
    assertEquals(
        Boolean.TRUE,
        pipPixels.get("allNormalPipsDark"),
        "Pip on 2/12 number disc should render in normal dark token text color");
  }

  @Test
  void modifyBoardSectionIsCollapsedByDefaultAndContextAwareAcrossSelections() {
    openApp();

    Locator modifyBoard = page.locator("#modify-board-section");
    Locator modifySummary = page.locator("#modify-board-section > summary");
    Locator modifyHint = page.locator("#modify-board-hint");
    Locator terrainSection = page.locator("#modify-terrain-section");
    Locator tokenSection = page.locator("#modify-token-section");
    Locator harborSection = page.locator("#modify-harbor-section");

    // 1. Starts open showing only the prompt hint while all three edit palettes are hidden
    assertEquals(Boolean.TRUE, modifyBoard.evaluate("el => el.open"));
    assertTrue(modifyHint.isVisible());
    assertEquals(
        "Select a Hex Tile, Harbor, or Coastal Path to edit.", textOf(modifyHint).trim());
    assertEquals("Modify Terrain", textOf(terrainSection.locator("> summary")).trim());
    assertEquals("Modify Token", textOf(tokenSection.locator("> summary")).trim());
    assertEquals("Modify Harbor", textOf(harborSection.locator("> summary")).trim());
    assertFalse(terrainSection.isVisible());
    assertFalse(tokenSection.isVisible());
    assertFalse(harborSection.isVisible());

    // 2. Clicking Modify Board collapses/hides it; clicking again expands it back
    modifySummary.click();
    assertEquals(Boolean.FALSE, modifyBoard.evaluate("el => el.open"));
    assertFalse(modifyHint.isVisible());
    modifySummary.click();
    assertEquals(Boolean.TRUE, modifyBoard.evaluate("el => el.open"));
    assertTrue(modifyHint.isVisible());
    // Collapse before selecting an entity to verify selection auto-opens Modify Board
    modifySummary.click();
    assertEquals(Boolean.FALSE, modifyBoard.evaluate("el => el.open"));

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors, getBoardIntersections,"
                + "   getBoardPaths, getPathEndpoints } = await import('/js/board-state.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const hex = getBoardHexTiles().find((t) => t.terrain !== 'DESERT');"
                + " const harbor = getBoardHarbors()[0];"
                + " const intersection = getBoardIntersections()[0];"
                + " const coastalNoHarbor = getBoardPaths().find((p) => p.type === 'COASTAL' && !p.harbor);"
                + " const cpEnds = getPathEndpoints(coastalNoHarbor);"
                + " const inlandPath = getBoardPaths().find((p) => p.type === 'INLAND');"
                + " const ipEnds = getPathEndpoints(inlandPath);"
                + " return {"
                + "   hex: { x: rect.left + hex.centerX, y: rect.top + hex.centerY },"
                + "   harbor: { x: rect.left + harbor._screenX, y: rect.top + harbor._screenY },"
                + "   intersection: { x: rect.left + intersection.x, y: rect.top + intersection.y },"
                + "   coastalNoHarbor: {"
                + "     x: rect.left + (cpEnds.start.x + cpEnds.end.x) / 2,"
                + "     y: rect.top + (cpEnds.start.y + cpEnds.end.y) / 2"
                + "   },"
                + "   inlandPath: {"
                + "     x: rect.left + (ipEnds.start.x + ipEnds.end.x) / 2,"
                + "     y: rect.top + (ipEnds.start.y + ipEnds.end.y) / 2"
                + "   }"
                + " };"
                + "}");

    // 3. Selecting a non-DESERT HexTile opens Modify Board with Terrain & Token only
    Map<String, Object> hex = requireMap(targets, "hex");
    clickPoint(hex);
    assertEquals(Boolean.TRUE, modifyBoard.evaluate("el => el.open"));
    assertFalse(modifyHint.isVisible());
    assertTrue(terrainSection.isVisible());
    assertTrue(tokenSection.isVisible());
    assertFalse(harborSection.isVisible());

    // Changing HexTile to DESERT hides Change Token; changing back to FOREST restores it
    page.locator(".terrain-btn[data-terrain='DESERT']").click();
    assertTrue(terrainSection.isVisible());
    assertFalse(tokenSection.isVisible());
    page.locator(".terrain-btn[data-terrain='FOREST']").click();
    assertTrue(terrainSection.isVisible());
    assertTrue(tokenSection.isVisible());

    // 4. Selecting a Harbor shows Modify Harbor with Remove enabled
    Locator harborSummary = page.locator("#modify-harbor-summary");
    Locator removeHarborBtn = page.locator(".harbor-btn[data-harbor='NONE']");
    clickPoint(requireMap(targets, "harbor"));
    assertEquals(Boolean.TRUE, modifyBoard.evaluate("el => el.open"));
    assertFalse(terrainSection.isVisible());
    assertFalse(tokenSection.isVisible());
    assertTrue(harborSection.isVisible());
    assertEquals("Modify Harbor", textOf(harborSummary).trim());
    assertFalse(removeHarborBtn.isDisabled());

    // 5. Selecting a COASTAL Path with no harbor shows Add Harbor with Remove disabled
    clickPoint(requireMap(targets, "coastalNoHarbor"));
    assertEquals(Boolean.TRUE, modifyBoard.evaluate("el => el.open"));
    assertFalse(terrainSection.isVisible());
    assertFalse(tokenSection.isVisible());
    assertTrue(harborSection.isVisible());
    assertEquals("Add Harbor", textOf(harborSummary).trim());
    assertTrue(removeHarborBtn.isDisabled());

    // 6. Selecting an Intersection hides all edit palettes and shows the view-only hint
    clickPoint(requireMap(targets, "intersection"));
    assertTrue(modifyHint.isVisible());
    assertFalse(terrainSection.isVisible());
    assertFalse(tokenSection.isVisible());
    assertFalse(harborSection.isVisible());

    // 7. Selecting an INLAND Path hides all edit palettes and shows the view-only hint
    Map<String, Object> inlandPath = requireMap(targets, "inlandPath");
    clickPoint(inlandPath);
    assertTrue(modifyHint.isVisible());
    assertFalse(terrainSection.isVisible());
    assertFalse(tokenSection.isVisible());
    assertFalse(harborSection.isVisible());
    clickPoint(inlandPath);
    assertEquals(
        "Select a Hex Tile, Harbor, or Coastal Path to edit.", textOf(modifyHint).trim());

    // 8. Re-select HexTile, toggle off to verify prompt returns, then click Modify Board to hide
    clickPoint(hex);
    assertTrue(terrainSection.isVisible());
    assertFalse(modifyHint.isVisible());
    clickPoint(hex);
    assertFalse(terrainSection.isVisible());
    assertTrue(modifyHint.isVisible());
    assertEquals(
        "Select a Hex Tile, Harbor, or Coastal Path to edit.", textOf(modifyHint).trim());
    modifySummary.click();
    assertEquals(Boolean.FALSE, modifyBoard.evaluate("el => el.open"));
  }

  @Test
  void modifiedIndicatorTracksEditsPreservesAcrossOrientationAndResizeAndClearsOnNewBoard() {
    openApp();

    Locator modifiedBadge = page.locator("#modified-badge");
    Locator statusText = page.locator("#status-text");

    // 1. Fresh board shows no Modified indicator
    assertFalse(modifiedBadge.isVisible());
    assertFalse(textOf(statusText).contains("Modified"));

    Map<String, Object> target =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors } = await import('/js/board-state.js');"
                + " const { findClickedHarbor } = await import('/js/geometry.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const tile = getBoardHexTiles().find((t) => t.terrain !== 'DESERT' && t.numberToken != null);"
                + " const harbor = getBoardHarbors().find((h) => findClickedHarbor(h._screenX, h._screenY)?.id === h.id) || getBoardHarbors().at(-1);"
                + " return {"
                + "   tileId: tile.id,"
                + "   origTerrain: tile.terrain,"
                + "   origToken: tile.numberToken,"
                + "   hexX: rect.left + tile.centerX,"
                + "   hexY: rect.top + tile.centerY,"
                + "   harborEdgeId: harbor.edgeId,"
                + "   origHarborType: harbor.type,"
                + "   harborX: rect.left + harbor._screenX,"
                + "   harborY: rect.top + harbor._screenY"
                + " };"
                + "}");

    // 2. Editing terrain shows Modified indicator; reverting terrain clears it accurately
    page.mouse()
        .click(
            requireNumber(target, "hexX").doubleValue(),
            requireNumber(target, "hexY").doubleValue());
    String editedTerrain = "MOUNTAINS".equals(target.get("origTerrain")) ? "FOREST" : "MOUNTAINS";
    page.locator(".terrain-btn[data-terrain='" + editedTerrain + "']").click();
    assertTrue(modifiedBadge.isVisible());
    assertEquals("Modified", textOf(modifiedBadge).trim());
    assertTrue(textOf(statusText).contains("| Modified"));

    page.locator(".terrain-btn[data-terrain='" + target.get("origTerrain") + "']").click();
    assertFalse(modifiedBadge.isVisible());
    assertFalse(textOf(statusText).contains("Modified"));

    // 3. Apply terrain, token, and harbor edits
    String editedToken =
        Integer.valueOf(8).equals(requireNumber(target, "origToken").intValue()) ? "6" : "8";
    page.locator(".terrain-btn[data-terrain='" + editedTerrain + "']").click();
    page.locator(".token-btn[data-token='" + editedToken + "']").click();

    page.mouse()
        .click(
            requireNumber(target, "harborX").doubleValue(),
            requireNumber(target, "harborY").doubleValue());
    String editedHarborType = "ORE".equals(target.get("origHarborType")) ? "WOOD" : "ORE";
    page.locator(".harbor-btn[data-harbor='" + editedHarborType + "']").click();
    assertTrue(modifiedBadge.isVisible());

    // 4. Switch orientation (flat) and resize viewport (portrait) -> all edits & Modified persist
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "flat"));
    page.waitForFunction(
        "async () => {"
            + " const { getBoardHexTiles, getHexVertices } = await import('/js/board-state.js');"
            + " const t = getBoardHexTiles()[0];"
            + " return t && getHexVertices(t).some((v) => Math.abs(v.y - t.centerY) < 1.0);"
            + "}");

    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> page.setViewportSize(390, 844));
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '').includes('| Modified')");

    Map<String, Object> afterResize =
        evalMap(
            "async ([tileId, edgeId]) => {"
                + " const { state } = await import('/js/board-state.js');"
                + " const tile = state.hexTileMap.get(tileId);"
                + " const path = state.pathMap.get(edgeId);"
                + " return {"
                + "   terrain: tile?.terrain,"
                + "   token: tile?.numberToken,"
                + "   harborType: path?.harbor?.type,"
                + "   isModified: state.isModified"
                + " };"
                + "}",
            List.of(
                Objects.requireNonNull(target.get("tileId")),
                Objects.requireNonNull(target.get("harborEdgeId"))));

    assertEquals(editedTerrain, afterResize.get("terrain"));
    assertEquals(Integer.parseInt(editedToken), requireNumber(afterResize, "token").intValue());
    assertEquals(editedHarborType, afterResize.get("harborType"));
    assertEquals(Boolean.TRUE, afterResize.get("isModified"));
    assertTrue(textOf(statusText).contains("| Modified"));

    // 5. Clicking Generate New Board clears Modified indicator and resets overrides
    page.setViewportSize(DESKTOP_WIDTH, DESKTOP_HEIGHT);
    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => {"
            + " const t = document.getElementById('status-text')?.textContent || '';"
            + " return t.startsWith('Seed:') && !t.includes('Modified');"
            + "}");
    assertFalse(modifiedBadge.isVisible());
    assertFalse(textOf(statusText).contains("Modified"));
  }

  @Test
  void resetToOriginalRestoresAllEditsAfterOrientationAndResizeAndHidesButton() {
    openApp();

    Locator resetBtn = page.locator("#reset-board-btn");
    Locator modifiedBadge = page.locator("#modified-badge");
    Locator statusText = page.locator("#status-text");

    // 1. Unmodified board hides and disables Reset to Original
    assertFalse(resetBtn.isVisible());
    assertTrue(resetBtn.isDisabled());

    String initialTileSignature = getBoardTileSignature();
    String initialHarborSignature = getBoardHarborSignature();

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors, getBoardPaths, getPathEndpoints } ="
                + "   await import('/js/board-state.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const tile = getBoardHexTiles().find((t) => t.terrain !== 'DESERT' && t.numberToken != null);"
                + " const harbor = getBoardHarbors()[0];"
                + " const vacantCoastal = getBoardPaths().find((p) => p.type === 'COASTAL' && !p.harbor);"
                + " const vcEnds = getPathEndpoints(vacantCoastal);"
                + " return {"
                + "   hexX: rect.left + tile.centerX,"
                + "   hexY: rect.top + tile.centerY,"
                + "   harborX: rect.left + harbor._screenX,"
                + "   harborY: rect.top + harbor._screenY,"
                + "   vacantEdgeId: vacantCoastal.id,"
                + "   vacantX: rect.left + (vcEnds.start.x + vcEnds.end.x) / 2,"
                + "   vacantY: rect.top + (vcEnds.start.y + vcEnds.end.y) / 2"
                + " };"
                + "}");

    // 2. Edit terrain+token (set to DESERT), remove an existing harbor, and add a new harbor
    page.mouse()
        .click(
            requireNumber(targets, "hexX").doubleValue(),
            requireNumber(targets, "hexY").doubleValue());
    page.locator(".terrain-btn[data-terrain='DESERT']").click();

    page.mouse()
        .click(
            requireNumber(targets, "harborX").doubleValue(),
            requireNumber(targets, "harborY").doubleValue());
    page.locator(".harbor-btn[data-harbor='NONE']").click();

    page.mouse()
        .click(
            requireNumber(targets, "vacantX").doubleValue(),
            requireNumber(targets, "vacantY").doubleValue());
    page.locator(".harbor-btn[data-harbor='ORE']").click();

    assertTrue(modifiedBadge.isVisible());
    assertTrue(resetBtn.isVisible());
    assertFalse(resetBtn.isDisabled());
    assertNotEquals(initialTileSignature, getBoardTileSignature());
    assertNotEquals(initialHarborSignature, getBoardHarborSignature());

    // 3. Switch orientation to flat and resize to mobile portrait -> Reset button stays active
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "flat"));
    page.waitForFunction(
        "async () => {"
            + " const { getBoardHexTiles, getHexVertices } = await import('/js/board-state.js');"
            + " const t = getBoardHexTiles()[0];"
            + " return t && getHexVertices(t).some((v) => Math.abs(v.y - t.centerY) < 1.0);"
            + "}");

    page.waitForResponse(
        resp -> resp.url().contains("/api/board") && resp.status() == 200,
        () -> page.setViewportSize(390, 844));
    page.locator("#menu-toggle").click();
    assertTrue(resetBtn.isVisible());

    // 4. Click Reset to Original -> restores exact baseline, preserves flat orientation, clears Modified
    resetBtn.click();

    assertEquals(initialTileSignature, getBoardTileSignature());
    assertEquals(initialHarborSignature, getBoardHarborSignature());
    assertFalse(hasPointyTopAlignment(), "Resetting should preserve current flat orientation");
    assertFalse(modifiedBadge.isVisible());
    assertFalse(resetBtn.isVisible());
    assertTrue(resetBtn.isDisabled());
    assertFalse(textOf(statusText).contains("Modified"));
    assertTrue(
        textOf("#selected-tile-info")
            .startsWith("Path #" + targets.get("vacantEdgeId") + " COASTAL"),
        "Removing a newly-added selected harbor via reset should select its coastal edge");
  }

  @Test
  void restoreTerrainRevertsOnlyTerrainEditsHandlesDesertAndClearsModifiedWhenTerrainOnly() {
    openApp();

    Locator resetBtn = page.locator("#reset-board-btn");
    Locator restoreTerrainBtn = page.locator("#restore-terrain-btn");
    Locator modifiedBadge = page.locator("#modified-badge");
    Locator tokenSection = page.locator("#modify-token-section");
    Locator statusText = page.locator("#status-text");

    // 1. Fresh unmodified board hides and disables Restore Terrain
    assertFalse(restoreTerrainBtn.isVisible());
    assertTrue(restoreTerrainBtn.isDisabled());

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors } = await import('/js/board-state.js');"
                + " const { findClickedHarbor } = await import('/js/geometry.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const resourceTiles = getBoardHexTiles().filter("
                + "   (t) => t.terrain !== 'DESERT' && t.terrain !== 'SEA' && t.numberToken != null"
                + " );"
                + " const desertTile = getBoardHexTiles().find((t) => t.terrain === 'DESERT');"
                + " const harbor = getBoardHarbors().find((h) => findClickedHarbor(h._screenX, h._screenY)?.id === h.id) || getBoardHarbors().at(-1);"
                + " return {"
                + "   t1Id: resourceTiles[0].id,"
                + "   t1Terrain: resourceTiles[0].terrain,"
                + "   t1Token: resourceTiles[0].numberToken,"
                + "   t1X: rect.left + resourceTiles[0].centerX,"
                + "   t1Y: rect.top + resourceTiles[0].centerY,"
                + "   t2Id: resourceTiles[1].id,"
                + "   t2Terrain: resourceTiles[1].terrain,"
                + "   t2Token: resourceTiles[1].numberToken,"
                + "   t2X: rect.left + resourceTiles[1].centerX,"
                + "   t2Y: rect.top + resourceTiles[1].centerY,"
                + "   desertId: desertTile.id,"
                + "   desertX: rect.left + desertTile.centerX,"
                + "   desertY: rect.top + desertTile.centerY,"
                + "   harborEdgeId: harbor.edgeId,"
                + "   harborType: harbor.type,"
                + "   harborX: rect.left + harbor._screenX,"
                + "   harborY: rect.top + harbor._screenY"
                + " };"
                + "}");

    // 2. Editing only a token keeps Restore Terrain hidden/disabled while Reset to Original shows
    page.mouse()
        .click(
            requireNumber(targets, "t1X").doubleValue(),
            requireNumber(targets, "t1Y").doubleValue());
    String editedToken =
        Integer.valueOf(8).equals(requireNumber(targets, "t1Token").intValue()) ? "6" : "8";
    page.locator(".token-btn[data-token='" + editedToken + "']").click();
    assertTrue(resetBtn.isVisible());
    assertFalse(restoreTerrainBtn.isVisible());
    assertTrue(restoreTerrainBtn.isDisabled());
    resetBtn.click();
    assertFalse(modifiedBadge.isVisible());

    // 3. Changing resource tile to DESERT (terrain-only edit) -> Restore Terrain reverts both
    //    terrain and baseline token, re-shows Modify Token, and clears Modified automatically
    page.locator(".terrain-btn[data-terrain='DESERT']").click();
    assertFalse(tokenSection.isVisible());
    assertTrue(modifiedBadge.isVisible());
    assertTrue(restoreTerrainBtn.isVisible());
    assertFalse(restoreTerrainBtn.isDisabled());

    restoreTerrainBtn.click();
    assertFalse(restoreTerrainBtn.isVisible());
    assertTrue(restoreTerrainBtn.isDisabled());
    assertFalse(modifiedBadge.isVisible());
    assertFalse(textOf(statusText).contains("Modified"));
    assertTrue(tokenSection.isVisible());
    assertTrue(
        textOf("#selected-tile-info")
            .contains(
                "HexTile #"
                    + targets.get("t1Id")
                    + " "
                    + targets.get("t1Terrain")
                    + " (Token "
                    + targets.get("t1Token")
                    + ")"));

    // 4. Mix terrain edits (including DESERT -> FOREST + token), token edit, and harbor edit,
    //    then click Restore Terrain while Harbor is selected -> reverts only terrains
    String editedTerrain1 =
        "MOUNTAINS".equals(targets.get("t1Terrain")) ? "FOREST" : "MOUNTAINS";
    page.locator(".terrain-btn[data-terrain='" + editedTerrain1 + "']").click();
    page.locator(".token-btn[data-token='" + editedToken + "']").click();

    page.mouse()
        .click(
            requireNumber(targets, "desertX").doubleValue(),
            requireNumber(targets, "desertY").doubleValue());
    page.locator(".terrain-btn[data-terrain='FOREST']").click();
    page.locator(".token-btn[data-token='9']").click();

    page.mouse()
        .click(
            requireNumber(targets, "harborX").doubleValue(),
            requireNumber(targets, "harborY").doubleValue());
    String editedHarborType = "ORE".equals(targets.get("harborType")) ? "WOOD" : "ORE";
    page.locator(".harbor-btn[data-harbor='" + editedHarborType + "']").click();

    assertTrue(restoreTerrainBtn.isVisible());
    assertFalse(restoreTerrainBtn.isDisabled());

    restoreTerrainBtn.click();

    Map<String, Object> afterRestore =
        evalMap(
            "async ([t1Id, desertId, harborEdgeId]) => {"
                + " const { state } = await import('/js/board-state.js');"
                + " const t1 = state.hexTileMap.get(t1Id);"
                + " const desert = state.hexTileMap.get(desertId);"
                + " const path = state.pathMap.get(harborEdgeId);"
                + " return {"
                + "   t1Terrain: t1?.terrain,"
                + "   t1Token: t1?.numberToken,"
                + "   desertTerrain: desert?.terrain,"
                + "   desertToken: desert?.numberToken,"
                + "   harborType: path?.harbor?.type,"
                + "   isModified: state.isModified"
                + " };"
                + "}",
            List.of(
                Objects.requireNonNull(targets.get("t1Id")),
                Objects.requireNonNull(targets.get("desertId")),
                Objects.requireNonNull(targets.get("harborEdgeId"))));

    assertEquals(targets.get("t1Terrain"), afterRestore.get("t1Terrain"));
    assertEquals(Integer.parseInt(editedToken), requireNumber(afterRestore, "t1Token").intValue());
    assertEquals("DESERT", afterRestore.get("desertTerrain"));
    assertNull(afterRestore.get("desertToken"));
    assertEquals(editedHarborType, afterRestore.get("harborType"));
    assertEquals(Boolean.TRUE, afterRestore.get("isModified"));
    assertFalse(restoreTerrainBtn.isVisible());
    assertTrue(restoreTerrainBtn.isDisabled());
    assertTrue(modifiedBadge.isVisible());
    assertTrue(resetBtn.isVisible());
    assertTrue(textOf(statusText).contains("| Modified"));
  }

  @Test
  void restoreTokensRevertsOnlyTokenEditsKeepsDesertTokenlessAndClearsModifiedWhenTokenOnly() {
    openApp();

    Locator resetBtn = page.locator("#reset-board-btn");
    Locator restoreTerrainBtn = page.locator("#restore-terrain-btn");
    Locator restoreTokensBtn = page.locator("#restore-tokens-btn");
    Locator modifiedBadge = page.locator("#modified-badge");
    Locator statusText = page.locator("#status-text");

    // 1. Fresh unmodified board hides and disables Restore Tokens
    assertFalse(restoreTokensBtn.isVisible());
    assertTrue(restoreTokensBtn.isDisabled());

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors } = await import('/js/board-state.js');"
                + " const { findClickedHarbor } = await import('/js/geometry.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const resourceTiles = getBoardHexTiles().filter("
                + "   (t) => t.terrain !== 'DESERT' && t.terrain !== 'SEA' && t.numberToken != null"
                + " );"
                + " const desertTile = getBoardHexTiles().find((t) => t.terrain === 'DESERT');"
                + " const harbor = getBoardHarbors().find((h) => findClickedHarbor(h._screenX, h._screenY)?.id === h.id) || getBoardHarbors().at(-1);"
                + " return {"
                + "   t1Id: resourceTiles[0].id,"
                + "   t1Terrain: resourceTiles[0].terrain,"
                + "   t1Token: resourceTiles[0].numberToken,"
                + "   t1X: rect.left + resourceTiles[0].centerX,"
                + "   t1Y: rect.top + resourceTiles[0].centerY,"
                + "   t2Id: resourceTiles[1].id,"
                + "   t2X: rect.left + resourceTiles[1].centerX,"
                + "   t2Y: rect.top + resourceTiles[1].centerY,"
                + "   desertId: desertTile.id,"
                + "   desertX: rect.left + desertTile.centerX,"
                + "   desertY: rect.top + desertTile.centerY,"
                + "   harborEdgeId: harbor.edgeId,"
                + "   harborType: harbor.type,"
                + "   harborX: rect.left + harbor._screenX,"
                + "   harborY: rect.top + harbor._screenY"
                + " };"
                + "}");

    // 2. Changing a resource tile to DESERT (terrain-only edit) keeps Restore Tokens hidden
    page.mouse()
        .click(
            requireNumber(targets, "t1X").doubleValue(),
            requireNumber(targets, "t1Y").doubleValue());
    page.locator(".terrain-btn[data-terrain='DESERT']").click();
    assertTrue(restoreTerrainBtn.isVisible());
    assertFalse(restoreTokensBtn.isVisible());
    assertTrue(restoreTokensBtn.isDisabled());
    restoreTerrainBtn.click();
    assertFalse(modifiedBadge.isVisible());

    // 3. Token-only edit -> Restore Tokens shows/enables, clicking it clears Modified automatically
    String editedToken =
        Integer.valueOf(8).equals(requireNumber(targets, "t1Token").intValue()) ? "6" : "8";
    page.locator(".token-btn[data-token='" + editedToken + "']").click();
    assertTrue(modifiedBadge.isVisible());
    assertTrue(restoreTokensBtn.isVisible());
    assertFalse(restoreTokensBtn.isDisabled());
    assertFalse(restoreTerrainBtn.isVisible());

    restoreTokensBtn.click();
    assertFalse(restoreTokensBtn.isVisible());
    assertTrue(restoreTokensBtn.isDisabled());
    assertFalse(modifiedBadge.isVisible());
    assertFalse(textOf(statusText).contains("Modified"));
    assertTrue(
        textOf("#selected-tile-info")
            .contains(
                "HexTile #"
                    + targets.get("t1Id")
                    + " "
                    + targets.get("t1Terrain")
                    + " (Token "
                    + targets.get("t1Token")
                    + ")"));

    // 4. Mix terrain + token edits, DESERT transitions, and harbor edit, then click Restore Tokens
    //    while Harbor is selected -> reverts only tokens and keeps DESERT tokenless
    String editedTerrain1 =
        "MOUNTAINS".equals(targets.get("t1Terrain")) ? "FOREST" : "MOUNTAINS";
    page.locator(".terrain-btn[data-terrain='" + editedTerrain1 + "']").click();
    page.locator(".token-btn[data-token='" + editedToken + "']").click();

    page.mouse()
        .click(
            requireNumber(targets, "t2X").doubleValue(),
            requireNumber(targets, "t2Y").doubleValue());
    page.locator(".terrain-btn[data-terrain='DESERT']").click();

    page.mouse()
        .click(
            requireNumber(targets, "desertX").doubleValue(),
            requireNumber(targets, "desertY").doubleValue());
    page.locator(".terrain-btn[data-terrain='FOREST']").click();
    page.locator(".token-btn[data-token='9']").click();

    page.mouse()
        .click(
            requireNumber(targets, "harborX").doubleValue(),
            requireNumber(targets, "harborY").doubleValue());
    String editedHarborType = "ORE".equals(targets.get("harborType")) ? "WOOD" : "ORE";
    page.locator(".harbor-btn[data-harbor='" + editedHarborType + "']").click();

    assertTrue(restoreTokensBtn.isVisible());
    assertFalse(restoreTokensBtn.isDisabled());

    restoreTokensBtn.click();

    Map<String, Object> afterRestore =
        evalMap(
            "async ([t1Id, t2Id, desertId, harborEdgeId]) => {"
                + " const { state } = await import('/js/board-state.js');"
                + " const t1 = state.hexTileMap.get(t1Id);"
                + " const t2 = state.hexTileMap.get(t2Id);"
                + " const desert = state.hexTileMap.get(desertId);"
                + " const path = state.pathMap.get(harborEdgeId);"
                + " return {"
                + "   t1Terrain: t1?.terrain,"
                + "   t1Token: t1?.numberToken,"
                + "   t2Terrain: t2?.terrain,"
                + "   t2Token: t2?.numberToken,"
                + "   desertTerrain: desert?.terrain,"
                + "   desertToken: desert?.numberToken,"
                + "   harborType: path?.harbor?.type,"
                + "   isModified: state.isModified"
                + " };"
                + "}",
            List.of(
                Objects.requireNonNull(targets.get("t1Id")),
                Objects.requireNonNull(targets.get("t2Id")),
                Objects.requireNonNull(targets.get("desertId")),
                Objects.requireNonNull(targets.get("harborEdgeId"))));

    assertEquals(editedTerrain1, afterRestore.get("t1Terrain"));
    assertEquals(
        requireNumber(targets, "t1Token").intValue(),
        requireNumber(afterRestore, "t1Token").intValue());
    assertEquals("DESERT", afterRestore.get("t2Terrain"));
    assertNull(afterRestore.get("t2Token"));
    assertEquals("FOREST", afterRestore.get("desertTerrain"));
    assertNull(afterRestore.get("desertToken"));
    assertEquals(editedHarborType, afterRestore.get("harborType"));
    assertEquals(Boolean.TRUE, afterRestore.get("isModified"));
    assertFalse(restoreTokensBtn.isVisible());
    assertTrue(restoreTokensBtn.isDisabled());
    assertTrue(restoreTerrainBtn.isVisible());
    assertTrue(resetBtn.isVisible());
    assertTrue(modifiedBadge.isVisible());
    assertTrue(textOf(statusText).contains("| Modified"));
  }

  @Test
  void restoreHarborsRevertsOnlyHarborEditsPreservesHitTestingAndClearsModifiedWhenHarborOnly() {
    openApp();

    Locator resetBtn = page.locator("#reset-board-btn");
    Locator restoreTerrainBtn = page.locator("#restore-terrain-btn");
    Locator restoreTokensBtn = page.locator("#restore-tokens-btn");
    Locator restoreHarborsBtn = page.locator("#restore-harbors-btn");
    Locator modifiedBadge = page.locator("#modified-badge");
    Locator statusText = page.locator("#status-text");
    Locator harborSummary = page.locator("#modify-harbor-summary");
    Locator removeHarborBtn = page.locator(".harbor-btn[data-harbor='NONE']");

    // 1. Fresh unmodified board hides and disables Restore Harbors
    assertFalse(restoreHarborsBtn.isVisible());
    assertTrue(restoreHarborsBtn.isDisabled());

    String initialHarborSignature = getBoardHarborSignature();

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors, getBoardPaths, getPathEndpoints } ="
                + "   await import('/js/board-state.js');"
                + " const { findClickedHarbor } = await import('/js/geometry.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const tile = getBoardHexTiles().find("
                + "   (t) => t.terrain !== 'DESERT' && t.terrain !== 'SEA' && t.numberToken != null"
                + " );"
                + " const harbor = getBoardHarbors().find("
                + "   (h) => findClickedHarbor(h._screenX, h._screenY)?.id === h.id"
                + " ) || getBoardHarbors().at(-1);"
                + " const vacantCoastal = getBoardPaths().find("
                + "   (p) => p.type === 'COASTAL' && !p.harbor"
                + " );"
                + " const vcEnds = getPathEndpoints(vacantCoastal);"
                + " return {"
                + "   tileId: tile.id,"
                + "   tileTerrain: tile.terrain,"
                + "   tileToken: tile.numberToken,"
                + "   tileX: rect.left + tile.centerX,"
                + "   tileY: rect.top + tile.centerY,"
                + "   harborEdgeId: harbor.edgeId,"
                + "   harborType: harbor.type,"
                + "   harborX: rect.left + harbor._screenX,"
                + "   harborY: rect.top + harbor._screenY,"
                + "   vacantEdgeId: vacantCoastal.id,"
                + "   vacantX: rect.left + (vcEnds.start.x + vcEnds.end.x) / 2,"
                + "   vacantY: rect.top + (vcEnds.start.y + vcEnds.end.y) / 2"
                + " };"
                + "}");

    // 2. Terrain-only edit keeps Restore Harbors hidden/disabled
    page.mouse()
        .click(
            requireNumber(targets, "tileX").doubleValue(),
            requireNumber(targets, "tileY").doubleValue());
    String editedTerrain = "MOUNTAINS".equals(targets.get("tileTerrain")) ? "FOREST" : "MOUNTAINS";
    page.locator(".terrain-btn[data-terrain='" + editedTerrain + "']").click();
    assertTrue(restoreTerrainBtn.isVisible());
    assertFalse(restoreHarborsBtn.isVisible());
    assertTrue(restoreHarborsBtn.isDisabled());
    resetBtn.click();
    assertFalse(modifiedBadge.isVisible());

    // 3. Harbor-only edit (adding a harbor on a vacant coastal edge) -> Restore Harbors reverts,
    //    reselects the vacant coastal path, and clears Modified automatically
    page.mouse()
        .click(
            requireNumber(targets, "vacantX").doubleValue(),
            requireNumber(targets, "vacantY").doubleValue());
    page.locator(".harbor-btn[data-harbor='ORE']").click();
    assertTrue(modifiedBadge.isVisible());
    assertTrue(restoreHarborsBtn.isVisible());
    assertFalse(restoreHarborsBtn.isDisabled());
    assertFalse(restoreTerrainBtn.isVisible());
    assertFalse(restoreTokensBtn.isVisible());

    restoreHarborsBtn.click();
    assertEquals(initialHarborSignature, getBoardHarborSignature());
    assertFalse(restoreHarborsBtn.isVisible());
    assertTrue(restoreHarborsBtn.isDisabled());
    assertFalse(modifiedBadge.isVisible());
    assertFalse(textOf(statusText).contains("Modified"));
    assertTrue(
        textOf("#selected-tile-info")
            .startsWith("Path #" + targets.get("vacantEdgeId") + " COASTAL"));
    assertEquals("Add Harbor", textOf(harborSummary).trim());
    assertTrue(removeHarborBtn.isDisabled());

    // 4. Mix terrain + token + harbor removal + harbor addition, then click Restore Harbors
    //    while HexTile is selected -> reverts only harbors and keeps terrain/token edits intact
    page.mouse()
        .click(
            requireNumber(targets, "harborX").doubleValue(),
            requireNumber(targets, "harborY").doubleValue());
    page.locator(".harbor-btn[data-harbor='NONE']").click();

    page.mouse()
        .click(
            requireNumber(targets, "vacantX").doubleValue(),
            requireNumber(targets, "vacantY").doubleValue());
    page.locator(".harbor-btn[data-harbor='WOOD']").click();

    page.mouse()
        .click(
            requireNumber(targets, "tileX").doubleValue(),
            requireNumber(targets, "tileY").doubleValue());
    String editedToken =
        Integer.valueOf(8).equals(requireNumber(targets, "tileToken").intValue()) ? "6" : "8";
    page.locator(".terrain-btn[data-terrain='" + editedTerrain + "']").click();
    page.locator(".token-btn[data-token='" + editedToken + "']").click();

    assertTrue(restoreHarborsBtn.isVisible());
    assertFalse(restoreHarborsBtn.isDisabled());

    restoreHarborsBtn.click();

    assertEquals(initialHarborSignature, getBoardHarborSignature());
    assertFalse(restoreHarborsBtn.isVisible());
    assertTrue(restoreHarborsBtn.isDisabled());
    assertTrue(restoreTerrainBtn.isVisible());
    assertTrue(restoreTokensBtn.isVisible());
    assertTrue(resetBtn.isVisible());
    assertTrue(modifiedBadge.isVisible());
    assertTrue(textOf(statusText).contains("| Modified"));

    Map<String, Object> afterRestore =
        evalMap(
            "async ([tileId, harborEdgeId]) => {"
                + " const { state } = await import('/js/board-state.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const tile = state.hexTileMap.get(tileId);"
                + " const path = state.pathMap.get(harborEdgeId);"
                + " const h = path?.harbor;"
                + " return {"
                + "   tileTerrain: tile?.terrain,"
                + "   tileToken: tile?.numberToken,"
                + "   restoredHarborType: h?.type,"
                + "   restoredHarborX: rect.left + h._screenX,"
                + "   restoredHarborY: rect.top + h._screenY"
                + " };"
                + "}",
            List.of(
                Objects.requireNonNull(targets.get("tileId")),
                Objects.requireNonNull(targets.get("harborEdgeId"))));

    assertEquals(editedTerrain, afterRestore.get("tileTerrain"));
    assertEquals(
        Integer.parseInt(editedToken), requireNumber(afterRestore, "tileToken").intValue());
    assertEquals(targets.get("harborType"), afterRestore.get("restoredHarborType"));

    // 5. Verify harbor hit-testing and re-editing continue to work accurately after restore
    page.mouse()
        .click(
            requireNumber(afterRestore, "restoredHarborX").doubleValue(),
            requireNumber(afterRestore, "restoredHarborY").doubleValue());
    assertTrue(textOf("#selected-tile-info").startsWith("Harbor #"));
    String reEditedType = "ORE".equals(targets.get("harborType")) ? "WOOD" : "ORE";
    page.locator(".harbor-btn[data-harbor='" + reEditedType + "']").click();
    assertTrue(restoreHarborsBtn.isVisible());
    assertFalse(restoreHarborsBtn.isDisabled());
    assertNotEquals(initialHarborSignature, getBoardHarborSignature());
  }

  @Test
  void poolMismatchIndicatorsTrackLiveEditsAndClearOnRestoreAcrossScenarios() {
    openApp();

    Locator poolStatus = page.locator("#pool-status");
    Locator poolLabel = page.locator("#pool-status-label");
    Locator mismatchCount = page.locator("#pool-mismatch-count");
    Locator mismatchList = page.locator("#pool-mismatch-list");

    // 1. Fresh catan-3-4 board hides #pool-status when balanced and shows exact box counts on palettes
    assertFalse(poolStatus.isVisible());
    assertFalse(mismatchCount.isVisible());
    assertFalse(mismatchList.isVisible());
    assertEquals(
        "4/4", textOf(page.locator(".terrain-btn[data-terrain='FOREST'] .palette-count")).trim());
    assertEquals(
        "1/1", textOf(page.locator(".terrain-btn[data-terrain='DESERT'] .palette-count")).trim());
    assertEquals(
        "2/2", textOf(page.locator(".token-btn[data-token='6'] .palette-count")).trim());
    assertEquals(
        "4/4", textOf(page.locator(".harbor-btn[data-harbor='GENERIC'] .palette-count")).trim());

    Map<String, Object> targets =
        evalMap(
            "async () => {"
                + " const { getBoardHexTiles, getBoardHarbors } = await import('/js/board-state.js');"
                + " const { findClickedHarbor } = await import('/js/geometry.js');"
                + " const rect = document.getElementById('board').getBoundingClientRect();"
                + " const forestTile = getBoardHexTiles().find("
                + "   (t) => t.terrain === 'FOREST' && t.numberToken != null"
                + " );"
                + " const harbor = getBoardHarbors().find("
                + "   (h) => findClickedHarbor(h._screenX, h._screenY)?.id === h.id"
                + " ) || getBoardHarbors().at(-1);"
                + " return {"
                + "   tileX: rect.left + forestTile.centerX,"
                + "   tileY: rect.top + forestTile.centerY,"
                + "   origToken: forestTile.numberToken,"
                + "   harborX: rect.left + harbor._screenX,"
                + "   harborY: rect.top + harbor._screenY,"
                + "   origHarborType: harbor.type"
                + " };"
                + "}");

    // 2. Manual terrain, token, and harbor edits immediately flag excess (+1) and missing (-1)
    page.mouse()
        .click(
            requireNumber(targets, "tileX").doubleValue(),
            requireNumber(targets, "tileY").doubleValue());
    page.locator(".terrain-btn[data-terrain='HILLS']").click();
    String editedToken =
        Integer.valueOf(8).equals(requireNumber(targets, "origToken").intValue()) ? "6" : "8";
    page.locator(".token-btn[data-token='" + editedToken + "']").click();

    page.mouse()
        .click(
            requireNumber(targets, "harborX").doubleValue(),
            requireNumber(targets, "harborY").doubleValue());
    String editedHarborType = "ORE".equals(targets.get("origHarborType")) ? "WOOD" : "ORE";
    page.locator(".harbor-btn[data-harbor='" + editedHarborType + "']").click();

    assertTrue(poolStatus.isVisible());
    assertEquals("Pool Mismatches", textOf(poolLabel).trim());
    assertTrue(mismatchCount.isVisible());
    assertEquals("6", textOf(mismatchCount).trim());
    assertTrue(mismatchList.isVisible());
    String mismatchText = textOf(mismatchList);
    assertTrue(mismatchText.contains("FOREST -1 (3/4)"));
    assertTrue(mismatchText.contains("HILLS +1 (4/3)"));
    assertTrue(mismatchText.contains(editedToken + " +1 (3/2)"));
    assertTrue(mismatchText.contains(editedHarborType + " +1 (2/1)"));
    assertEquals(
        "3/4", textOf(page.locator(".terrain-btn[data-terrain='FOREST'] .palette-count")).trim());
    assertEquals(
        "4/3", textOf(page.locator(".terrain-btn[data-terrain='HILLS'] .palette-count")).trim());

    // 3. Restoring hides #pool-status and restores balanced palette counts immediately
    page.locator("#reset-board-btn").click();
    assertFalse(poolStatus.isVisible());
    assertFalse(mismatchCount.isVisible());
    assertFalse(mismatchList.isVisible());
    assertEquals(
        "4/4", textOf(page.locator(".terrain-btn[data-terrain='FOREST'] .palette-count")).trim());
    assertEquals(
        "3/3", textOf(page.locator(".terrain-btn[data-terrain='HILLS'] .palette-count")).trim());

    // 4. Generating a catan-5-6 board updates expected box pools cleanly and keeps #pool-status hidden
    page.selectOption("#scenario-select", "catan-5-6");
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("scenario=catan-5-6")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => document.querySelector('.terrain-btn[data-terrain=\"FOREST\"] .palette-count')"
            + "?.textContent?.trim() === '6/6'");

    assertFalse(poolStatus.isVisible());
    assertFalse(mismatchCount.isVisible());
    assertEquals(
        "2/2", textOf(page.locator(".terrain-btn[data-terrain='DESERT'] .palette-count")).trim());
    assertEquals(
        "3/3", textOf(page.locator(".token-btn[data-token='6'] .palette-count")).trim());
    assertEquals(
        "5/5", textOf(page.locator(".harbor-btn[data-harbor='GENERIC'] .palette-count")).trim());
    assertEquals(
        "2/2", textOf(page.locator(".harbor-btn[data-harbor='SHEEP'] .palette-count")).trim());
  }

  @Test
  void restrictionsSectionTogglesRecommendedHarborPlacementAndStagesUntilGenerate() {
    openApp();

    Locator generationGroup = page.locator("#board-generation-group");
    Locator restrictionsSection = generationGroup.locator("#restrictions-section");
    Locator recommendedCheckbox = restrictionsSection.locator("#recommended-harbors-checkbox");

    // 1. Restrictions section sits inside Generate New Board, expanded by default, with
    //    Recommended harbor placement checked and zero shared harbor intersections
    assertTrue(restrictionsSection.isVisible());
    assertEquals(Boolean.TRUE, restrictionsSection.evaluate("el => el.open"));
    assertTrue(recommendedCheckbox.isVisible());
    assertTrue(recommendedCheckbox.isChecked());
    assertEquals(
        "RECOMMENDED_HARBOR_PLACEMENT",
        page.evaluate(
            "() => new URLSearchParams(window.location.search).get('boardGenerationRestrictions')"));
    assertZeroSharedHarborIntersections(9);

    // 2. Toggling the checkbox stages the change without calling /api/board until Generate New Board
    String initialHarbors = getBoardHarborSignature();
    List<String> stagedRequests = new ArrayList<>();
    page.onRequest(
        req -> {
          if (req.url().contains("/api/board")) {
            stagedRequests.add(req.url());
          }
        });

    recommendedCheckbox.uncheck();
    page.waitForTimeout(150);
    assertFalse(recommendedCheckbox.isChecked());
    assertTrue(
        stagedRequests.isEmpty(),
        () -> "Toggling a restriction alone must not trigger /api/board: " + stagedRequests);
    assertEquals(initialHarbors, getBoardHarborSignature());

    // Orientation switch preserves the committed RECOMMENDED_HARBOR_PLACEMENT restriction
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("orientation=flat")
                && resp.url().contains("boardGenerationRestrictions=RECOMMENDED_HARBOR_PLACEMENT")
                && resp.status() == 200,
        () -> page.selectOption("#orientation-select", "flat"));
    assertEquals(initialHarbors, getBoardHarborSignature());

    // 3. Clicking Generate New Board with seed=42 and checkbox unchecked omits param
    page.locator("#seed-input").fill("42");
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("seed=42")
                && !resp.url().contains("boardGenerationRestrictions=")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => new URLSearchParams(window.location.search)"
            + ".get('boardGenerationRestrictions') === ''");
    String unconstrainedHarbors42 = getBoardHarborSignature();

    // 4. Re-checking Recommended harbor placement with the same seed=42 sends
    //    boardGenerationRestrictions=RECOMMENDED_HARBOR_PLACEMENT with zero shared intersections
    recommendedCheckbox.check();
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("seed=42")
                && resp.url().contains("boardGenerationRestrictions=RECOMMENDED_HARBOR_PLACEMENT")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => new URLSearchParams(window.location.search).get('boardGenerationRestrictions')"
            + " === 'RECOMMENDED_HARBOR_PLACEMENT'");
    assertZeroSharedHarborIntersections(9);
    String recommendedHarbors42 = getBoardHarborSignature();
    assertNotEquals(unconstrainedHarbors42, recommendedHarbors42);

    // 5. Generate catan-5-6 with Recommended harbor placement -> 11 harbors, zero shared vertices
    page.selectOption("#scenario-select", "catan-5-6");
    page.waitForResponse(
        resp ->
            resp.url().contains("/api/board")
                && resp.url().contains("scenario=catan-5-6")
                && resp.url().contains("boardGenerationRestrictions=RECOMMENDED_HARBOR_PLACEMENT")
                && resp.status() == 200,
        () -> page.locator("#shuffle-btn").click());
    page.waitForFunction(
        "() => (document.getElementById('status-text')?.textContent || '')"
            + ".includes('30 HexTiles, 109 paths')");
    assertZeroSharedHarborIntersections(11);

    // 6. URL query parameter boardGenerationRestrictions= (empty) initializes unchecked on load
    page.navigate(baseUrl() + "/?scenario=catan-5-6&seed=42&boardGenerationRestrictions=");
    waitForBoardReady();
    assertFalse(page.locator("#recommended-harbors-checkbox").isChecked());
    assertEquals(
        "",
        page.evaluate(
            "() => new URLSearchParams(window.location.search).get('boardGenerationRestrictions')"));

    // 7. Mobile viewport keeps Restrictions visible and usable inside the sidebar drawer
    openAppWithViewport(390, 844);
    page.locator("#menu-toggle").click();
    assertTrue(page.locator("#restrictions-section").isVisible());
    assertTrue(page.locator("#recommended-harbors-checkbox").isVisible());
    assertTrue(page.locator("#recommended-harbors-checkbox").isChecked());
  }

  private void assertZeroSharedHarborIntersections(int expectedHarborCount) {
    Map<String, Object> harborStats =
        evalMap(
            "async () => {"
                + " const { getBoardHarbors } = await import('/js/board-state.js');"
                + " const harbors = getBoardHarbors();"
                + " const endpoints = new Set();"
                + " let shared = false;"
                + " for (const h of harbors) {"
                + "   for (const id of h.intersectionIds || []) {"
                + "     if (endpoints.has(id)) shared = true;"
                + "     endpoints.add(id);"
                + "   }"
                + " }"
                + " return {"
                + "   harborCount: harbors.length,"
                + "   uniqueEndpoints: endpoints.size,"
                + "   hasSharedEndpoint: shared"
                + " };"
                + "}");
    assertEquals(expectedHarborCount, requireNumber(harborStats, "harborCount").intValue());
    assertEquals(expectedHarborCount * 2, requireNumber(harborStats, "uniqueEndpoints").intValue());
    assertEquals(Boolean.FALSE, harborStats.get("hasSharedEndpoint"));
  }

  private String getBoardHarborSignature() {
    return Objects.requireNonNull(
        (String)
            page.evaluate(
                "async () => {"
                    + " const { getBoardHarbors } = await import('/js/board-state.js');"
                    + " return getBoardHarbors()"
                    + "   .slice()"
                    + "   .sort((a, b) => a.edgeId - b.edgeId)"
                    + "   .map((h) => `${h.edgeId}:${h.type}`)"
                    + "   .join('|');"
                    + "}"));
  }

  private String getBoardTileSignature() {
    return Objects.requireNonNull(
        (String)
            page.evaluate(
                "async () => {"
                    + " const { getBoardHexTiles } = await import('/js/board-state.js');"
                    + " return getBoardHexTiles()"
                    + "   .map((t) => `${t.id}:${t.terrain}:${t.numberToken ?? 'none'}`)"
                    + "   .join('|');"
                    + "}"));
  }

  private String textOf(String selector) {
    return textOf(page.locator(selector));
  }

  private String textOf(Locator locator) {
    return Objects.requireNonNull(locator.textContent(), "Expected non-null textContent");
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> evalMap(String expression) {
    return Objects.requireNonNull((Map<String, Object>) page.evaluate(expression));
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> evalMap(String expression, Object arg) {
    return Objects.requireNonNull((Map<String, Object>) page.evaluate(expression, arg));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> requireMap(Map<String, Object> parent, String key) {
    return Objects.requireNonNull((Map<String, Object>) parent.get(key), "Missing map: " + key);
  }

  private static Number requireNumber(Map<String, Object> map, String key) {
    return Objects.requireNonNull((Number) map.get(key), "Missing number: " + key);
  }

  private void clickPoint(Map<String, Object> target) {
    page.mouse()
        .click(
            requireNumber(target, "x").doubleValue(), requireNumber(target, "y").doubleValue());
  }

  @SuppressWarnings("unchecked")
  private List<String> activeDatasetValues(String selector, String datasetKey) {
    return Objects.requireNonNull(
        (List<String>)
            page.evaluate(
                "([sel, key]) => Array.from(document.querySelectorAll(sel + '.active'))"
                    + ".map((el) => el.dataset[key])",
                List.of(selector, datasetKey)));
  }

  private boolean hasPointyTopAlignment() {
    return Boolean.TRUE.equals(
        page.evaluate(
            "async () => {"
                + " const { getBoardHexTiles, getHexVertices } ="
                + "   await import('/js/board-state.js');"
                + " const tile = getBoardHexTiles()[0];"
                + " return getHexVertices(tile).some((v) => Math.abs(v.x - tile.centerX) < 1.0);"
                + "}"));
  }

  private int getCurrentHarborCount() {
    return Objects.requireNonNull(
            (Number)
                page.evaluate(
                    "async () => {"
                        + " const { getBoardHarbors } = await import('/js/board-state.js');"
                        + " return getBoardHarbors().length;"
                        + "}"))
        .intValue();
  }

  private static String extractSeedLabel(String statusText) {
    int pipeIdx = statusText.indexOf('|');
    return pipeIdx > 0 ? statusText.substring(0, pipeIdx).trim() : statusText.trim();
  }
}
