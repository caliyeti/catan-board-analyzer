import {
  state,
  captureBoardSnapshot,
  captureBoardOverrides,
  applyBoardOverrides,
  normalizeBoardGenerationRestrictions,
  boardGenerationRestrictionsEqual,
  getBoardHexSeed,
  rebuildLookupMaps,
  getSelectedHexTile,
  getSelectedIntersection,
  getSelectedPath,
  getSelectedHarbor,
} from "./board-state.js";
import { calculateAutoRadius, resolveOrientation } from "./geometry.js";
import { renderCanvas } from "./board-renderer.js";
import {
  dom,
  updateActiveSeedDisplay,
  updateModifiedIndicator,
  updateSelection,
} from "./ui.js";

// ============================================================================
// API & DATA FETCHING
// ============================================================================

/** @type {number|null} */
let debounceTimer = null;

/** @type {AbortController|null} */
let activeController = null;

/**
 * Synchronizes the browser URL query parameters (`scenario`, `seed`, and active
 * `boardGenerationRestrictions`) without pushing extra history entries.
 *
 * @param {string} scenario
 * @param {string} seed
 * @param {Iterable<string>} [boardGenerationRestrictions]
 */
export function syncUrlParams(scenario, seed, boardGenerationRestrictions) {
  if (typeof window === "undefined" || !window.history?.replaceState) return;
  try {
    const url = new URL(window.location.href);
    if (scenario) {
      url.searchParams.set("scenario", scenario);
    }
    if (seed) {
      url.searchParams.set("seed", seed);
    }
    if (boardGenerationRestrictions != null) {
      const normalized = normalizeBoardGenerationRestrictions(
        boardGenerationRestrictions
      );
      url.searchParams.set(
        "boardGenerationRestrictions",
        normalized.join(",")
      );
    }
    window.history.replaceState(null, "", url.toString());
  } catch (err) {
    console.warn("Unable to sync URL parameters:", err);
  }
}

/**
 * Builds query parameters for `GET /api/board`, omitting `seed` when none is
 * supplied so the backend generates a random seed.
 *
 * @param {Object} options
 * @param {string} options.orientation
 * @param {string} options.scenario
 * @param {string|number} options.hexRadius
 * @param {number} options.canvasWidth
 * @param {number} options.canvasHeight
 * @param {string|null|undefined} [options.seed]
 * @param {Iterable<string>|null|undefined} [options.boardGenerationRestrictions]
 * @returns {URLSearchParams}
 */
export function buildBoardQueryParams({
  orientation,
  scenario,
  hexRadius,
  canvasWidth,
  canvasHeight,
  seed,
  boardGenerationRestrictions,
}) {
  const params = new URLSearchParams({
    orientation,
    scenario,
    hexRadius: String(hexRadius),
    canvasWidth: String(canvasWidth),
    canvasHeight: String(canvasHeight),
  });
  const normalizedSeed = seed != null ? String(seed).trim() : "";
  if (normalizedSeed !== "") {
    params.set("seed", normalizedSeed);
  }
  const normalizedRestrictions = normalizeBoardGenerationRestrictions(
    boardGenerationRestrictions
  );
  if (normalizedRestrictions.length > 0) {
    params.set(
      "boardGenerationRestrictions",
      normalizedRestrictions.join(",")
    );
  }
  return params;
}

/**
 * Fetches a board layout from `GET /api/board` for the current container size,
 * scenario, orientation, and optional seed, adopts the backend-returned seed
 * into `state.seed`, and updates state, selection UI, and canvas.
 *
 * @returns {Promise<void>}
 */
export async function fetchAndRenderGrid() {
  if (!dom.container) return;

  const rect = dom.container.getBoundingClientRect();
  const width = Math.round(rect.width);
  const height = Math.round(rect.height);

  if (width <= 0 || height <= 0) return;

  const selectedOrientation = dom.orientationSelect?.value || "best-fit";
  const scenario =
    state.activeScenario || dom.scenarioSelect?.value || "catan-3-4";
  const activeBoardGenerationRestrictions =
    normalizeBoardGenerationRestrictions(
      state.activeBoardGenerationRestrictions
    );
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

  const params = buildBoardQueryParams({
    orientation,
    scenario,
    hexRadius,
    canvasWidth: width,
    canvasHeight: height,
    seed: state.seed,
    boardGenerationRestrictions: activeBoardGenerationRestrictions,
  });

  try {
    if (dom.statusText) {
      dom.statusText.textContent = "Fetching...";
    }
    const response = await fetch(`/api/board?${params.toString()}`, {
      signal: activeController.signal,
    });

    if (!response.ok) {
      if (dom.statusText) {
        dom.statusText.textContent = `Error: HTTP ${response.status}`;
      }
      console.error(`Failed to fetch board: HTTP ${response.status}`);
      return;
    }

    const freshBoard = await response.json();
    if (freshBoard.seed != null && String(freshBoard.seed).trim() !== "") {
      state.seed = String(freshBoard.seed);
    }
    const sameGeneratedBoard =
      state.baselineSnapshot !== null &&
      state.boardData !== null &&
      state.baselineSnapshot.scenario === String(freshBoard.scenario ?? "") &&
      state.baselineSnapshot.seed === String(freshBoard.seed ?? "") &&
      boardGenerationRestrictionsEqual(
        state.baselineSnapshot.boardGenerationRestrictions,
        activeBoardGenerationRestrictions
      );

    if (sameGeneratedBoard) {
      const overrides = captureBoardOverrides(state.boardData);
      applyBoardOverrides(freshBoard, overrides);
    } else {
      state.baselineSnapshot = captureBoardSnapshot(
        freshBoard,
        activeBoardGenerationRestrictions
      );
    }

    state.boardData = freshBoard;
    state.cssSize = { width, height };
    state.statusMeta = { width, height, orientation, selectedOrientation };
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

    updateActiveSeedDisplay(seedLabel);
    syncUrlParams(scenario, seedLabel, activeBoardGenerationRestrictions);
    updateModifiedIndicator();
  } catch (err) {
    if (err.name !== "AbortError") {
      if (dom.statusText) {
        dom.statusText.textContent = `Error: ${err.message}`;
      }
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
