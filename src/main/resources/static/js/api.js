import {
  state,
  getBoardHexSeed,
  getBoardHexTiles,
  getBoardPaths,
  rebuildLookupMaps,
  getSelectedHexTile,
  getSelectedIntersection,
  getSelectedPath,
  getSelectedHarbor,
} from "./board-state.js";
import { calculateAutoRadius, resolveOrientation } from "./geometry.js";
import { renderCanvas } from "./board-renderer.js";
import { dom, updateActiveSeedDisplay, updateSelection } from "./ui.js";

// ============================================================================
// API & DATA FETCHING
// ============================================================================

/** @type {number|null} */
let debounceTimer = null;

/** @type {AbortController|null} */
let activeController = null;

/**
 * Synchronizes the browser URL query parameters (`scenario` and `seed`) without
 * pushing extra history entries.
 *
 * @param {string} scenario
 * @param {string} seed
 */
export function syncUrlParams(scenario, seed) {
  if (typeof window === "undefined" || !window.history?.replaceState) return;
  try {
    const url = new URL(window.location.href);
    if (scenario) {
      url.searchParams.set("scenario", scenario);
    }
    if (seed) {
      url.searchParams.set("seed", seed);
    }
    window.history.replaceState(null, "", url.toString());
  } catch (err) {
    console.warn("Unable to sync URL parameters:", err);
  }
}

/**
 * Fetches a board layout from `GET /api/board` for the current container size,
 * scenario, orientation, and seed, then updates state, selection UI, and canvas.
 *
 * @returns {Promise<void>}
 */
export async function fetchAndRenderGrid() {
  if (!dom.container) return;

  const rect = dom.container.getBoundingClientRect();
  const width = Math.round(rect.width);
  const height = Math.round(rect.height);

  if (width <= 0 || height <= 0) return;

  const selectedOrientation = dom.orientationSelect.value;
  const scenario = state.activeScenario || dom.scenarioSelect.value;
  const orientation = resolveOrientation(
    selectedOrientation,
    width,
    height,
    scenario
  );
  const hexRadius = calculateAutoRadius(
    width,
    height,
    orientation,
    scenario
  ).toFixed(2);

  activeController?.abort();
  activeController = new AbortController();

  const params = new URLSearchParams({
    orientation,
    scenario,
    hexRadius,
    canvasWidth: String(width),
    canvasHeight: String(height),
    seed: String(state.seed),
  });

  try {
    dom.statusText.textContent = "Fetching...";
    const response = await fetch(`/api/board?${params.toString()}`, {
      signal: activeController.signal,
    });

    if (!response.ok) {
      dom.statusText.textContent = `Error: HTTP ${response.status}`;
      console.error(`Failed to fetch board: HTTP ${response.status}`);
      return;
    }

    state.boardData = await response.json();
    state.cssSize = { width, height };
    rebuildLookupMaps();

    const activeHexTile = getSelectedHexTile();
    const activeIntersection = getSelectedIntersection();
    const activePath = getSelectedPath();
    const activeHarbor = getSelectedHarbor();

    if (!activeHexTile) state.selectedHexTileId = null;
    if (!activeIntersection) state.selectedIntersectionId = null;
    if (!activePath) state.selectedPathId = null;
    if (!activeHarbor) state.selectedHarborId = null;

    updateSelection({
      hexTile: activeHexTile,
      intersection: activeIntersection,
      path: activePath,
      harbor: activeHarbor,
    });

    renderCanvas(dom.canvas, dom.ctx);
    const seed = getBoardHexSeed();
    const seedLabel = seed !== null ? `${seed}` : "";
    const isBestFit =
      selectedOrientation === "best-fit" || selectedOrientation === "auto";
    const orientationLabel = orientation === "flat" ? "Flat-Top" : "Pointy-Top";
    const bestFitSuffix = isBestFit ? ` | Best Fit (${orientationLabel})` : "";

    updateActiveSeedDisplay(seedLabel);
    syncUrlParams(scenario, seedLabel);
    dom.statusText.textContent = `Seed: ${seedLabel} | ${getBoardHexTiles().length} HexTiles, ${getBoardPaths().length} paths (${width}×${height}px)${bestFitSuffix}`;
  } catch (err) {
    if (err.name !== "AbortError") {
      dom.statusText.textContent = `Error: ${err.message}`;
      console.error("Failed to fetch board:", err);
    }
  }
}

/**
 * Schedules a debounced `fetchAndRenderGrid` call.
 *
 * @param {number} [delayMs=0]
 */
export function scheduleFetch(delayMs = 0) {
  clearTimeout(debounceTimer);
  debounceTimer = setTimeout(fetchAndRenderGrid, delayMs);
}
