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
  seed: String(Date.now()),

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
 * Rebuilds the fast ID-to-entity lookup maps from `state.boardData`.
 */
export function rebuildLookupMaps() {
  state.hexTileMap = new Map(getBoardHexTiles().map((t) => [t.id, t]));
  state.intersectionMap = new Map(getBoardIntersections().map((i) => [i.id, i]));
  state.pathMap = new Map(getBoardPaths().map((p) => [p.id, p]));
  state.harborMap = new Map(getBoardHarbors().map((h) => [h.id, h]));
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
