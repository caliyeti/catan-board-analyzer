// ============================================================================
// BOARD STATE & LOOKUP HELPERS
// ============================================================================

/** @type {BoardState} */
export const state = {
  // Board Data & Fast Lookups
  boardData: null,
  hexTileMap: new Map(),
  intersectionMap: new Map(),
  pathMap: new Map(),
  harborMap: new Map(),
  activeScenario: null,
  activeBoardGenerationRestrictions: [],
  seed: String(Date.now()),
  baselineSnapshot: null,
  isModified: false,
  statusMeta: null,

  // Viewport
  cssSize: { width: 0, height: 0 },

  // Active Selections
  selectedHexTileId: null,
  selectedIntersectionId: null,
  selectedPathId: null,
  selectedHarborId: null,

  // Active Editor Brushes
  brushTerrain: null,
  brushToken: null,
  brushHarbor: null,
};

/**
 * Clears all active element selection IDs in application state.
 */
export function clearSelection() {
  state.selectedHexTileId = null;
  state.selectedIntersectionId = null;
  state.selectedPathId = null;
  state.selectedHarborId = null;
}

/** @returns {string|null} */
export function getBoardHexSeed() {
  if (state.boardData?.seed != null && String(state.boardData.seed).trim() !== "") {
    return String(state.boardData.seed);
  }
  return state.seed != null && String(state.seed).trim() !== ""
    ? String(state.seed)
    : null;
}

/** @returns {HexTile[]} */
export function getBoardHexTiles() {
  if (!state.boardData) return [];
  return state.boardData.hexTiles || [];
}

/** @returns {Intersection[]} */
export function getBoardIntersections() {
  return Array.isArray(state.boardData?.intersections) ? state.boardData.intersections : [];
}

/** @returns {Path[]} */
export function getBoardPaths() {
  return Array.isArray(state.boardData?.paths) ? state.boardData.paths : [];
}

/** @returns {Harbor[]} */
export function getBoardHarbors() {
  return Array.isArray(state.boardData?.harbors) ? state.boardData.harbors : [];
}

/**
 * Clears the unmodified baseline snapshot and resets dirty state before
 * generating a fresh board.
 */
export function clearBaselineSnapshot() {
  state.baselineSnapshot = null;
  state.isModified = false;
}

/**
 * Normalizes a list or set of board generation restriction keys by trimming,
 * uppercasing, deduplicating, dropping blanks, and sorting alphabetically.
 *
 * @param {Iterable<string>|null|undefined} restrictions
 * @returns {string[]}
 */
export function normalizeBoardGenerationRestrictions(restrictions) {
  if (!restrictions) return [];
  const normalized = new Set();
  for (const item of restrictions) {
    if (typeof item !== "string") continue;
    const key = item.trim().toUpperCase();
    if (key) {
      normalized.add(key);
    }
  }
  return [...normalized].sort();
}

/**
 * Returns `true` when two board generation restriction lists represent the
 * exact same set of enabled {@link BoardGenerationRestriction} keys.
 *
 * @param {Iterable<string>|null|undefined} first
 * @param {Iterable<string>|null|undefined} second
 * @returns {boolean}
 */
export function boardGenerationRestrictionsEqual(first, second) {
  const a = normalizeBoardGenerationRestrictions(first);
  const b = normalizeBoardGenerationRestrictions(second);
  if (a.length !== b.length) return false;
  for (let i = 0; i < a.length; i++) {
    if (a[i] !== b[i]) return false;
  }
  return true;
}

/**
 * Captures a coordinate-independent snapshot of a board's terrains, number
 * tokens, and coastal harbor assignments (keyed by coastal path `edgeId`).
 *
 * @param {BoardData|null|undefined} boardData
 * @param {Iterable<string>} [boardGenerationRestrictions]
 * @returns {BoardSnapshot|null}
 */
export function captureBoardSnapshot(boardData, boardGenerationRestrictions) {
  if (!boardData) return null;

  const terrains = new Map();
  const tokens = new Map();
  for (const tile of boardData.hexTiles || []) {
    terrains.set(tile.id, tile.terrain);
    tokens.set(tile.id, tile.numberToken ?? null);
  }

  const harbors = new Map();
  for (const harbor of boardData.harbors || []) {
    harbors.set(harbor.edgeId, harbor.type);
  }

  /** @type {BoardSnapshot} */
  const snapshot = {
    scenario: String(boardData.scenario ?? ""),
    seed: String(boardData.seed ?? ""),
    terrains,
    tokens,
    harbors,
  };
  if (boardGenerationRestrictions != null) {
    snapshot.boardGenerationRestrictions = normalizeBoardGenerationRestrictions(
      boardGenerationRestrictions
    );
  }
  return snapshot;
}

/**
 * Captures the current editable terrains, tokens, and harbors (preserving
 * harbor IDs) so manual edits survive orientation changes and window resizes.
 *
 * @param {BoardData|null|undefined} boardData
 * @returns {BoardOverrides|null}
 */
export function captureBoardOverrides(boardData) {
  if (!boardData) return null;

  const terrains = new Map();
  const tokens = new Map();
  for (const tile of boardData.hexTiles || []) {
    terrains.set(tile.id, tile.terrain);
    tokens.set(tile.id, tile.numberToken ?? null);
  }

  const harbors = new Map();
  for (const harbor of boardData.harbors || []) {
    harbors.set(harbor.edgeId, { id: harbor.id, type: harbor.type });
  }

  return { terrains, tokens, harbors };
}

/**
 * Re-applies captured terrain, number-token, and harbor overrides onto a
 * freshly computed board layout (for example after an orientation change or
 * viewport resize).
 *
 * @param {BoardData} targetBoardData
 * @param {BoardOverrides|null|undefined} overrides
 */
export function applyBoardOverrides(targetBoardData, overrides) {
  if (!targetBoardData || !overrides) return;

  for (const tile of targetBoardData.hexTiles || []) {
    if (overrides.terrains.has(tile.id)) {
      tile.terrain = overrides.terrains.get(tile.id);
    }
    if (overrides.tokens.has(tile.id)) {
      tile.numberToken = overrides.tokens.get(tile.id);
    }
  }

  const rebuiltHarbors = [];
  for (const path of targetBoardData.paths || []) {
    path.harbor = null;
    if (overrides.harbors.has(path.id)) {
      const override = overrides.harbors.get(path.id);
      /** @type {Harbor} */
      const harbor = {
        id: override.id,
        edgeId: path.id,
        type: override.type,
        intersectionIds: [path.startIntersectionId, path.endIntersectionId],
      };
      path.harbor = harbor;
      rebuiltHarbors.push(harbor);
    }
  }
  targetBoardData.harbors = rebuiltHarbors;
}

/**
 * Returns true if the given terrain cannot hold a number token (`DESERT` or `SEA`).
 *
 * @param {string|null|undefined} terrain
 * @returns {boolean}
 */
function isNonTokenTerrain(terrain) {
  return terrain === "DESERT" || terrain === "SEA";
}

/**
 * Restores all hex tile terrains on `targetBoardData` from `baseline` without
 * modifying pixel coordinates, orientation, canvas dimensions, or harbors.
 * Handles `DESERT`/`SEA` non-token transitions cleanly: restored `DESERT`/`SEA`
 * tiles clear `numberToken` to `null`, while tiles previously changed to
 * `DESERT`/`SEA` recover their baseline token when restored to a resource tile.
 *
 * @param {BoardData} targetBoardData
 * @param {BoardSnapshot|null|undefined} baseline
 */
export function restoreTerrainsFromSnapshot(targetBoardData, baseline) {
  if (!targetBoardData || !baseline) return;
  for (const tile of targetBoardData.hexTiles || []) {
    if (!baseline.terrains.has(tile.id)) continue;
    const prevTerrain = tile.terrain;
    const restoredTerrain = baseline.terrains.get(tile.id);
    tile.terrain = restoredTerrain;

    if (isNonTokenTerrain(restoredTerrain)) {
      tile.numberToken = null;
    } else if (isNonTokenTerrain(prevTerrain) && tile.numberToken == null) {
      tile.numberToken = baseline.tokens.has(tile.id)
        ? baseline.tokens.get(tile.id)
        : null;
    }
  }
}

/**
 * Restores all hex tile number tokens on `targetBoardData` from `baseline`
 * without modifying terrains, harbors, pixel coordinates, or orientation.
 * Non-producing terrains (`DESERT`, `SEA`) always remain tokenless (`null`).
 *
 * @param {BoardData} targetBoardData
 * @param {BoardSnapshot|null|undefined} baseline
 */
export function restoreTokensFromSnapshot(targetBoardData, baseline) {
  if (!targetBoardData || !baseline) return;
  for (const tile of targetBoardData.hexTiles || []) {
    if (isNonTokenTerrain(tile.terrain)) {
      tile.numberToken = null;
    } else if (baseline.tokens.has(tile.id)) {
      tile.numberToken = baseline.tokens.get(tile.id);
    }
  }
}

/**
 * Restores all coastal harbors and `path.harbor` links on `targetBoardData`
 * from `baseline` while preserving current pixel coordinates and orientation.
 *
 * @param {BoardData} targetBoardData
 * @param {BoardSnapshot|null|undefined} baseline
 */
export function restoreHarborsFromSnapshot(targetBoardData, baseline) {
  if (!targetBoardData || !baseline) return;
  const restoredHarbors = [];
  let nextHarborId = 1;

  for (const path of targetBoardData.paths || []) {
    path.harbor = null;
    if (baseline.harbors.has(path.id)) {
      /** @type {Harbor} */
      const harbor = {
        id: nextHarborId++,
        edgeId: path.id,
        type: baseline.harbors.get(path.id),
        intersectionIds: [path.startIntersectionId, path.endIntersectionId],
      };
      path.harbor = harbor;
      restoredHarbors.push(harbor);
    }
  }
  targetBoardData.harbors = restoredHarbors;
}

/**
 * Restores all terrains, number tokens, and harbors on `targetBoardData` back
 * to the unmodified `baseline` snapshot while preserving the current viewport
 * layout, pixel coordinates, and orientation.
 *
 * @param {BoardData} targetBoardData
 * @param {BoardSnapshot|null|undefined} baseline
 */
export function restoreBoardFromSnapshot(targetBoardData, baseline) {
  if (!targetBoardData || !baseline) return;
  restoreTerrainsFromSnapshot(targetBoardData, baseline);
  restoreTokensFromSnapshot(targetBoardData, baseline);
  restoreHarborsFromSnapshot(targetBoardData, baseline);
}

/**
 * Compares the current board against an unmodified {@link BoardSnapshot} across
 * terrains, number tokens, and harbors (matched by coastal `edgeId`).
 *
 * @param {BoardSnapshot|null|undefined} baseline
 * @param {BoardData|null|undefined} boardData
 * @returns {BoardDiffSummary}
 */
export function computeBoardDiff(baseline, boardData) {
  if (!baseline || !boardData) {
    return {
      isModified: false,
      hasTerrainChanges: false,
      hasTokenChanges: false,
      hasHarborChanges: false,
    };
  }

  let hasTerrainChanges = false;
  let hasTokenChanges = false;
  const tiles = boardData.hexTiles || [];

  if (tiles.length !== baseline.terrains.size) {
    hasTerrainChanges = true;
  }
  for (const tile of tiles) {
    if (baseline.terrains.get(tile.id) !== tile.terrain) {
      hasTerrainChanges = true;
    }
    const currentToken = tile.numberToken ?? null;
    const expectedToken = isNonTokenTerrain(tile.terrain)
      ? null
      : baseline.tokens.has(tile.id)
        ? baseline.tokens.get(tile.id)
        : null;
    if (expectedToken !== currentToken) {
      hasTokenChanges = true;
    }
  }

  let hasHarborChanges = false;
  const currentHarbors = boardData.harbors || [];
  if (currentHarbors.length !== baseline.harbors.size) {
    hasHarborChanges = true;
  } else {
    for (const harbor of currentHarbors) {
      if (baseline.harbors.get(harbor.edgeId) !== harbor.type) {
        hasHarborChanges = true;
        break;
      }
    }
  }

  return {
    isModified: hasTerrainChanges || hasTokenChanges || hasHarborChanges,
    hasTerrainChanges,
    hasTokenChanges,
    hasHarborChanges,
  };
}

/**
 * Builds an ordered {@link PoolItemDiff} map and filtered mismatch list by
 * comparing actual board counts against expected scenario box counts.
 *
 * @param {Map<string, number>} actualCounts
 * @param {Object.<string, number>|null|undefined} expectedMap
 * @param {string[]} preferredOrder
 * @param {boolean} [sortNumeric=false]
 * @returns {{ map: Map<string, PoolItemDiff>, mismatches: PoolItemDiff[] }}
 */
function buildPoolCategoryDiff(
  actualCounts,
  expectedMap,
  preferredOrder,
  sortNumeric = false
) {
  const keySet = new Set();
  const orderedKeys = [];

  for (const key of preferredOrder) {
    if (
      (expectedMap && Object.prototype.hasOwnProperty.call(expectedMap, key)) ||
      actualCounts.has(key)
    ) {
      keySet.add(key);
      orderedKeys.push(key);
    }
  }

  const remainingKeys = [];
  if (expectedMap) {
    for (const key of Object.keys(expectedMap)) {
      if (!keySet.has(key)) {
        keySet.add(key);
        remainingKeys.push(key);
      }
    }
  }
  for (const key of actualCounts.keys()) {
    if (!keySet.has(key)) {
      keySet.add(key);
      remainingKeys.push(key);
    }
  }

  if (sortNumeric) {
    remainingKeys.sort((a, b) => Number(a) - Number(b));
  } else {
    remainingKeys.sort();
  }

  const allKeys = [...orderedKeys, ...remainingKeys];
  if (sortNumeric) {
    allKeys.sort((a, b) => Number(a) - Number(b));
  }

  /** @type {Map<string, PoolItemDiff>} */
  const map = new Map();
  /** @type {PoolItemDiff[]} */
  const mismatches = [];

  for (const key of allKeys) {
    const actual = actualCounts.get(key) || 0;
    const expected =
      expectedMap && Object.prototype.hasOwnProperty.call(expectedMap, key)
        ? Number(expectedMap[key]) || 0
        : 0;
    const delta = actual - expected;
    /** @type {PoolItemDiff} */
    const item = { key, actual, expected, delta };
    map.set(key, item);
    if (delta !== 0) {
      mismatches.push(item);
    }
  }

  return { map, mismatches };
}

/**
 * Computes live item-pool differences (`actual - expected`) across terrains,
 * dice-roll number tokens (`2`–`12`), and harbors using `boardData.expectedPools`.
 *
 * @param {BoardData|null|undefined} boardData
 * @returns {PoolDiffSummary}
 */
export function computePoolDiff(boardData) {
  const expected = boardData?.expectedPools;
  const hasExpectedPools = Boolean(
    expected &&
      (Object.keys(expected.terrains || {}).length > 0 ||
        Object.keys(expected.numberTokens || {}).length > 0 ||
        Object.keys(expected.harbors || {}).length > 0)
  );

  if (!boardData || !hasExpectedPools) {
    return {
      hasExpectedPools: false,
      hasMismatches: false,
      totalMismatches: 0,
      terrains: new Map(),
      tokens: new Map(),
      harbors: new Map(),
      terrainMismatches: [],
      tokenMismatches: [],
      harborMismatches: [],
    };
  }

  /** @type {Map<string, number>} */
  const actualTerrains = new Map();
  /** @type {Map<string, number>} */
  const actualTokens = new Map();
  for (const tile of boardData.hexTiles || []) {
    if (tile.terrain) {
      actualTerrains.set(tile.terrain, (actualTerrains.get(tile.terrain) || 0) + 1);
    }
    if (tile.numberToken != null) {
      const tokenKey = String(tile.numberToken);
      actualTokens.set(tokenKey, (actualTokens.get(tokenKey) || 0) + 1);
    }
  }

  /** @type {Map<string, number>} */
  const actualHarbors = new Map();
  for (const harbor of boardData.harbors || []) {
    if (harbor.type) {
      actualHarbors.set(harbor.type, (actualHarbors.get(harbor.type) || 0) + 1);
    }
  }

  const terrainResult = buildPoolCategoryDiff(
    actualTerrains,
    expected.terrains,
    ["FOREST", "PASTURE", "FIELDS", "HILLS", "MOUNTAINS", "DESERT", "SEA"],
    false
  );
  const tokenResult = buildPoolCategoryDiff(
    actualTokens,
    expected.numberTokens,
    ["2", "3", "4", "5", "6", "8", "9", "10", "11", "12"],
    true
  );
  const harborResult = buildPoolCategoryDiff(
    actualHarbors,
    expected.harbors,
    ["GENERIC", "WOOD", "SHEEP", "WHEAT", "BRICK", "ORE"],
    false
  );

  const totalMismatches =
    terrainResult.mismatches.length +
    tokenResult.mismatches.length +
    harborResult.mismatches.length;

  return {
    hasExpectedPools: true,
    hasMismatches: totalMismatches > 0,
    totalMismatches,
    terrains: terrainResult.map,
    tokens: tokenResult.map,
    harbors: harborResult.map,
    terrainMismatches: terrainResult.mismatches,
    tokenMismatches: tokenResult.mismatches,
    harborMismatches: harborResult.mismatches,
  };
}

/**
 * Rebuilds the fast ID-to-entity lookup maps from `state.boardData` and links
 * each coastal `path.harbor` reference to the canonical `Harbor` object in
 * `state.boardData.harbors` so harbor edits never leave stale deserialized
 * copies on `Path` objects.
 */
export function rebuildLookupMaps() {
  state.hexTileMap = new Map(getBoardHexTiles().map((t) => [t.id, t]));
  state.intersectionMap = new Map(getBoardIntersections().map((i) => [i.id, i]));
  state.pathMap = new Map(getBoardPaths().map((p) => [p.id, p]));
  state.harborMap = new Map(getBoardHarbors().map((h) => [h.id, h]));

  const harborByEdgeId = new Map(getBoardHarbors().map((h) => [h.edgeId, h]));
  for (const path of getBoardPaths()) {
    path.harbor = harborByEdgeId.get(path.id) || null;
  }
}

/**
 * @param {HexTile} hexTile
 * @returns {Intersection[]}
 */
export function getHexVertices(hexTile) {
  return (hexTile.intersectionIds || [])
    .map((id) => state.intersectionMap.get(id))
    .filter(Boolean);
}

/**
 * @param {Path} path
 * @returns {PathEndpoints|null}
 */
export function getPathEndpoints(path) {
  const start = state.intersectionMap.get(path.startIntersectionId);
  const end = state.intersectionMap.get(path.endIntersectionId);
  if (!start || !end) return null;
  return { start, end };
}

/**
 * Collects, deduplicates, and sorts (by tile ID) all hex tiles touched by the
 * given endpoint intersections, falling back to `fallbackTileIds` when
 * intersection adjacency data is unavailable.
 *
 * @param {number[]} intersectionIds
 * @param {number[]} [fallbackTileIds=[]]
 * @returns {HexTile[]}
 */
export function getTouchingHexTilesForIntersections(
  intersectionIds,
  fallbackTileIds = []
) {
  const tileMap = new Map();

  for (const intersectionId of intersectionIds || []) {
    const intersection = state.intersectionMap.get(intersectionId);
    for (const tileId of intersection?.adjacentHexTileIds || []) {
      const tile = state.hexTileMap.get(tileId);
      if (tile && !tileMap.has(tile.id)) {
        tileMap.set(tile.id, tile);
      }
    }
  }

  if (tileMap.size === 0) {
    for (const tileId of fallbackTileIds || []) {
      const tile = state.hexTileMap.get(tileId);
      if (tile && !tileMap.has(tile.id)) {
        tileMap.set(tile.id, tile);
      }
    }
  }

  return [...tileMap.values()].sort((a, b) => a.id - b.id);
}

/**
 * Removes a harbor by ID from `state.boardData`, `state.harborMap`, and its linked path.
 *
 * @param {number} harborId
 */
export function removeHarbor(harborId) {
  if (!Array.isArray(state.boardData?.harbors)) return;
  const idx = state.boardData.harbors.findIndex((h) => h.id === harborId);
  if (idx === -1) return;

  const [removed] = state.boardData.harbors.splice(idx, 1);
  state.harborMap.delete(harborId);

  const linkedPath = state.pathMap.get(removed.edgeId);
  if (linkedPath) {
    linkedPath.harbor = null;
  }
}

/** @returns {HexTile|null} */
export function getSelectedHexTile() {
  return state.selectedHexTileId !== null
    ? state.hexTileMap.get(state.selectedHexTileId) || null
    : null;
}

/** @returns {Path|null} */
export function getSelectedPath() {
  return state.selectedPathId !== null
    ? state.pathMap.get(state.selectedPathId) || null
    : null;
}

/** @returns {Intersection|null} */
export function getSelectedIntersection() {
  return state.selectedIntersectionId !== null
    ? state.intersectionMap.get(state.selectedIntersectionId) || null
    : null;
}

/** @returns {Harbor|null} */
export function getSelectedHarbor() {
  return state.selectedHarborId !== null
    ? state.harborMap.get(state.selectedHarborId) || null
    : null;
}
