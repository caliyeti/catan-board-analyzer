// ============================================================================
// TYPE DEFINITIONS (JSDoc)
// ============================================================================

/**
 * @typedef {Object} Point2D
 * @property {number} x
 * @property {number} y
 */

/**
 * @typedef {'FOREST'|'PASTURE'|'FIELDS'|'HILLS'|'MOUNTAINS'|'DESERT'|'SEA'} TerrainType
 */

/**
 * @typedef {'GENERIC'|'WOOD'|'SHEEP'|'WHEAT'|'BRICK'|'ORE'} HarborType
 */

/**
 * @typedef {HarborType|'NONE'|'REMOVE'} HarborBrushValue
 */

/**
 * @typedef {'INLAND'|'COASTAL'|'SEA'|'RIVER'} PathType
 */

/**
 * @typedef {'pointy'|'flat'} BoardOrientation
 */

/**
 * @callback CssColorReader
 * @param {string} varName
 * @returns {string}
 */

/**
 * @typedef {Object} TerrainStyle
 * @property {string} fill
 * @property {string} text
 * @property {string} label
 */

/**
 * @typedef {Object} HarborStyle
 * @property {string} ratio
 * @property {string} fill
 * @property {string} text
 * @property {string} label
 */

/**
 * @typedef {Object} PathStyle
 * @property {string} stroke
 * @property {string} hover
 * @property {string} selected
 * @property {number} widthFactor
 */

/**
 * @typedef {Object} BoardColors
 * @property {string} terrainDefaultFill
 * @property {string} hexSelectedStroke
 * @property {string} hexLabelText
 * @property {string} tokenChitFill
 * @property {string} tokenChitStroke
 * @property {string} tokenTextNormal
 * @property {string} tokenTextHighProb
 * @property {string} intersectionFill
 * @property {string} intersectionSelectedFill
 * @property {string} intersectionSelectedStroke
 * @property {string} harborStroke
 * @property {string} harborSelectedStroke
 */

/**
 * @typedef {Object} Theme
 * @property {Object.<TerrainType, TerrainStyle>} terrains
 * @property {Object.<HarborType, HarborStyle>} harbors
 * @property {Object.<PathType, PathStyle>} paths
 * @property {BoardColors} board
 */

/**
 * @typedef {Object} HexTile
 * @property {number} id
 * @property {number} q
 * @property {number} r
 * @property {TerrainType|string} terrain
 * @property {number|null} numberToken
 * @property {number} centerX
 * @property {number} centerY
 * @property {number[]} intersectionIds
 */

/**
 * @typedef {Object} Intersection
 * @property {number} id
 * @property {number} x
 * @property {number} y
 * @property {number[]} adjacentHexTileIds
 * @property {number[]} adjacentPathIds
 */

/**
 * @typedef {Object} Harbor
 * @property {number} id
 * @property {number} edgeId
 * @property {HarborType|string} type
 * @property {number[]} intersectionIds
 * @property {Point2D[]} [_screenPoly] - Client-side cached polygon vertices for hit-testing
 * @property {number} [_screenX] - Client-side cached center X for hit-testing
 * @property {number} [_screenY] - Client-side cached center Y for hit-testing
 * @property {number} [_screenR] - Client-side cached bounding radius for hit-testing
 */

/**
 * @typedef {Object} Path
 * @property {number} id
 * @property {PathType|string} type
 * @property {number} startIntersectionId
 * @property {number} endIntersectionId
 * @property {number[]} adjacentHexTileIds
 * @property {Harbor|null} harbor
 */

/**
 * @typedef {Object} BoardData
 * @property {BoardOrientation|string} orientation
 * @property {string} scenario
 * @property {number} seed
 * @property {number} hexRadius
 * @property {number} [radius]
 * @property {number} canvasWidth
 * @property {number} canvasHeight
 * @property {HexTile[]} hexTiles
 * @property {Intersection[]} intersections
 * @property {Harbor[]} harbors
 * @property {Path[]} paths
 */

/**
 * @typedef {Object} BoardSelection
 * @property {HexTile|null} [hexTile]
 * @property {Path|null} [path]
 * @property {Intersection|null} [intersection]
 * @property {Harbor|null} [harbor]
 */

/**
 * @typedef {Object} HarborPolygon
 * @property {Point2D[]} points
 * @property {Point2D} center
 * @property {Point2D} anchor
 * @property {Point2D} baseCenter
 * @property {number} gap
 * @property {number} midX
 * @property {number} midY
 * @property {number} tx
 * @property {number} ty
 * @property {number} ox
 * @property {number} oy
 * @property {number} baseWidth
 * @property {number} height
 */

/**
 * @typedef {Object} PathEndpoints
 * @property {Intersection} start
 * @property {Intersection} end
 */

/**
 * @typedef {Object} ViewportSize
 * @property {number} width
 * @property {number} height
 */

/**
 * @typedef {Object} AppState
 * @property {number|null} debounceTimer
 * @property {AbortController|null} activeController
 * @property {BoardData|null} boardData
 * @property {Map<number, HexTile>} hexTileMap
 * @property {Map<number, Intersection>} intersectionMap
 * @property {Map<number, Path>} pathMap
 * @property {Map<number, Harbor>} harborMap
 * @property {number} seed
 * @property {ViewportSize} cssSize
 * @property {number|null} selectedHexTileId
 * @property {number|null} selectedIntersectionId
 * @property {number|null} selectedPathId
 * @property {number|null} selectedHarborId
 * @property {TerrainType|string|null} brushTerrain
 * @property {string|null} brushToken
 * @property {HarborBrushValue|string|null} brushHarbor
 */

// ============================================================================
// CONSTANTS & CONFIGURATION
// ============================================================================
const PADDING = 24;

/**
 * @returns {CssColorReader}
 */
function createCssColorReader() {
  const styles = getComputedStyle(document.documentElement);
  return (varName) => {
    const value = styles.getPropertyValue(varName).trim();
    if (!value) {
      console.warn(`Missing CSS color variable: ${varName}`);
    }
    return value;
  };
}

/**
 * @param {CssColorReader} read
 * @returns {Object.<TerrainType, TerrainStyle>}
 */
function getTerrainStylesFromCss(read) {
  return {
    FOREST: {
      fill: read("--terrain-forest-fill"),
      text: read("--terrain-forest-text"),
      label: "Forest",
    },
    PASTURE: {
      fill: read("--terrain-pasture-fill"),
      text: read("--terrain-pasture-text"),
      label: "Pasture",
    },
    FIELDS: {
      fill: read("--terrain-fields-fill"),
      text: read("--terrain-fields-text"),
      label: "Fields",
    },
    HILLS: {
      fill: read("--terrain-hills-fill"),
      text: read("--terrain-hills-text"),
      label: "Hills",
    },
    MOUNTAINS: {
      fill: read("--terrain-mountains-fill"),
      text: read("--terrain-mountains-text"),
      label: "Mountains",
    },
    DESERT: {
      fill: read("--terrain-desert-fill"),
      text: read("--terrain-desert-text"),
      label: "Desert",
    },
    SEA: {
      fill: read("--terrain-sea-fill"),
      text: read("--terrain-sea-text"),
      label: "Sea",
    },
  };
}

/**
 * @param {CssColorReader} read
 * @returns {Object.<HarborType, HarborStyle>}
 */
function getHarborStylesFromCss(read) {
  return {
    GENERIC: {
      ratio: "3:1",
      fill: read("--harbor-generic-fill"),
      text: read("--harbor-generic-text"),
      label: "?",
    },
    WOOD: {
      ratio: "2:1",
      fill: read("--harbor-wood-fill"),
      text: read("--harbor-wood-text"),
      label: "Wood",
    },
    SHEEP: {
      ratio: "2:1",
      fill: read("--harbor-sheep-fill"),
      text: read("--harbor-sheep-text"),
      label: "Sheep",
    },
    WHEAT: {
      ratio: "2:1",
      fill: read("--harbor-wheat-fill"),
      text: read("--harbor-wheat-text"),
      label: "Wheat",
    },
    BRICK: {
      ratio: "2:1",
      fill: read("--harbor-brick-fill"),
      text: read("--harbor-brick-text"),
      label: "Brick",
    },
    ORE: {
      ratio: "2:1",
      fill: read("--harbor-ore-fill"),
      text: read("--harbor-ore-text"),
      label: "Ore",
    },
  };
}

/**
 * @param {CssColorReader} read
 * @returns {Object.<PathType, PathStyle>}
 */
function getPathStylesFromCss(read) {
  const selected = read("--path-selected");

  return {
    INLAND: {
      stroke: read("--path-inland"),
      hover: read("--path-inland-hover"),
      selected,
      widthFactor: 0.045,
    },
    COASTAL: {
      stroke: read("--path-coastal"),
      hover: read("--path-coastal-hover"),
      selected,
      widthFactor: 0.06,
    },
    SEA: {
      stroke: read("--path-sea"),
      hover: read("--path-sea-hover"),
      selected,
      widthFactor: 0.05,
    },
    RIVER: {
      stroke: read("--path-river"),
      hover: read("--path-river-hover"),
      selected,
      widthFactor: 0.09,
    },
  };
}

/**
 * @param {CssColorReader} read
 * @returns {BoardColors}
 */
function getBoardColorsFromCss(read) {
  return {
    terrainDefaultFill: read("--terrain-default-fill"),
    hexSelectedStroke: read("--board-selection-stroke"),
    hexLabelText: read("--hex-label-text"),
    tokenChitFill: read("--token-chit-fill"),
    tokenChitStroke: read("--token-chit-stroke"),
    tokenTextNormal: read("--token-text-normal"),
    tokenTextHighProb: read("--token-text-high-prob"),
    intersectionFill: read("--intersection-fill"),
    intersectionSelectedFill: read("--intersection-selected-fill"),
    intersectionSelectedStroke: read("--intersection-selected-stroke"),
    harborStroke: read("--harbor-stroke"),
    harborSelectedStroke: read("--harbor-selected-stroke"),
  };
}

/**
 * @returns {Theme}
 */
function loadThemeFromCss() {
  const read = createCssColorReader();
  return {
    terrains: getTerrainStylesFromCss(read),
    harbors: getHarborStylesFromCss(read),
    paths: getPathStylesFromCss(read),
    board: getBoardColorsFromCss(read),
  };
}

const THEME = loadThemeFromCss();
const TERRAIN_STYLES = THEME.terrains;
const HARBOR_STYLES = THEME.harbors;
const PATH_STYLES = THEME.paths;
const BOARD_COLORS = THEME.board;

// ============================================================================
// DOM ELEMENTS
// ============================================================================

const canvas = document.getElementById("board");

const dom = {
  // Layout & Navigation
  menuToggle: document.getElementById("menu-toggle"),
  sidebar: document.getElementById("sidebar"),

  // Canvas & Context
  container: document.getElementById("canvas-container"),
  canvas,
  ctx: canvas?.getContext("2d"),

  // Board Controls & Status
  orientationSelect: document.getElementById("orientation-select"),
  scenarioSelect: document.getElementById("scenario-select"),
  shuffleBtn: document.getElementById("shuffle-btn"),
  selectedHexTileInfo: document.getElementById("selected-tile-info"),
  statusText: document.getElementById("status-text"),

  // Tool Palettes
  terrainButtons: document.querySelectorAll(".terrain-btn"),
  tokenButtons: document.querySelectorAll(".token-btn"),
  harborButtons: document.querySelectorAll(".harbor-btn"),
};

// ============================================================================
// APPLICATION STATE
// ============================================================================

/** @type {AppState} */
const state = {
  // Network & Timing
  debounceTimer: null,
  activeController: null,

  // Board Data & Fast Lookups
  boardData: null,
  hexTileMap: new Map(),
  intersectionMap: new Map(),
  pathMap: new Map(),
  harborMap: new Map(),
  seed: Date.now(),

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

function clearSelection() {
  state.selectedHexTileId = null;
  state.selectedIntersectionId = null;
  state.selectedPathId = null;
  state.selectedHarborId = null;
}

// ============================================================================
// DATA & STATE HELPERS
// ============================================================================

/** @returns {number|null} */
function getBoardHexSeed() {
  return state.boardData?.seed ?? null;
}

/** @returns {HexTile[]} */
function getBoardHexTiles() {
  if (!state.boardData) return [];
  return state.boardData.hexTiles || [];
}

/** @returns {Intersection[]} */
function getBoardIntersections() {
  return Array.isArray(state.boardData?.intersections) ? state.boardData.intersections : [];
}

/** @returns {Path[]} */
function getBoardPaths() {
  return Array.isArray(state.boardData?.paths) ? state.boardData.paths : [];
}

/** @returns {Harbor[]} */
function getBoardHarbors() {
  return Array.isArray(state.boardData?.harbors) ? state.boardData.harbors : [];
}

function rebuildLookupMaps() {
  state.hexTileMap = new Map(getBoardHexTiles().map((t) => [t.id, t]));
  state.intersectionMap = new Map(getBoardIntersections().map((i) => [i.id, i]));
  state.pathMap = new Map(getBoardPaths().map((p) => [p.id, p]));
  state.harborMap = new Map(getBoardHarbors().map((h) => [h.id, h]));
}

/**
 * @param {HexTile} hexTile
 * @returns {Intersection[]}
 */
function geHexVertices(hexTile) {
  return (hexTile.intersectionIds || [])
    .map((id) => state.intersectionMap.get(id))
    .filter(Boolean);
}

/**
 * @param {Path} path
 * @returns {PathEndpoints|null}
 */
function getPathEndpoints(path) {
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
function getTouchingHexTilesForIntersections(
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
 * @param {number} harborId
 */
function removeHarbor(harborId) {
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
function getSelectedHexTile() {
  return state.selectedHexTileId !== null
    ? state.hexTileMap.get(state.selectedHexTileId) || null
    : null;
}

/** @returns {Path|null} */
function getSelectedPath() {
  return state.selectedPathId !== null
      ? state.pathMap.get(state.selectedPathId) || null
      : null;
}

/** @returns {Intersection|null} */
function getSelectedIntersection() {
  return state.selectedIntersectionId !== null
      ? state.intersectionMap.get(state.selectedIntersectionId) || null
      : null;
}

/** @returns {Harbor|null} */
function getSelectedHarbor() {
  return state.selectedHarborId !== null
    ? state.harborMap.get(state.selectedHarborId) || null
    : null;
}

// ============================================================================
// GEOMETRY & HIT-TESTING
// foreground first, background last
// Harbor → Intersection → Path → HexTile
// ============================================================================

function calculateAutoRadius(width, height, orientation, scenario) {
  const availW = Math.max(100, width - PADDING * 2);
  const availH = Math.max(100, height - PADDING * 2);

  const isLargeBoard = scenario === "catan-5-6" || Number(scenario) === 30;
  const majorSpan = (isLargeBoard ? 6 : 5) + 1.2;
  const minorMultiplier = (isLargeBoard ? 11 : 8) + 1.5;
  const sqrt3 = Math.sqrt(3);

  const [rByWidth, rByHeight] =
    orientation === "flat"
      ? [availW / minorMultiplier, availH / (majorSpan * sqrt3)]
      : [availW / (majorSpan * sqrt3), availH / minorMultiplier];

  return Math.max(10, Math.min(rByWidth, rByHeight));
}

function isPointInPolygon(px, py, vertices) {
  if (!Array.isArray(vertices) || vertices.length < 3) return false;
  let inside = false;
  for (let i = 0, j = vertices.length - 1; i < vertices.length; j = i++) {
    const xi = vertices[i].x;
    const yi = vertices[i].y;
    const xj = vertices[j].x;
    const yj = vertices[j].y;
    const dy = yj - yi;
    if (Math.abs(dy) < 1e-9) continue;
    const intersect =
        yi > py !== yj > py && px < ((xj - xi) * (py - yi)) / dy + xi;
    if (intersect) inside = !inside;
  }
  return inside;
}

function pointToSegmentDistance(px, py, x1, y1, x2, y2) {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const lenSq = dx * dx + dy * dy;
  if (lenSq === 0) return Math.hypot(px - x1, py - y1);

  const t = Math.max(0, Math.min(1, ((px - x1) * dx + (py - y1) * dy) / lenSq));
  return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
}

/**
 * @param {Point2D} v1
 * @param {Point2D} v2
 * @param {number} nx
 * @param {number} ny
 * @param {number} radius
 * @returns {HarborPolygon}
 */
function getHarborPolygon(v1, v2, nx, ny, radius) {
  const edgeDx = v2.x - v1.x;
  const edgeDy = v2.y - v1.y;
  const edgeLen = Math.hypot(edgeDx, edgeDy) || 1;
  const tx = edgeDx / edgeLen;
  const ty = edgeDy / edgeLen;

  const midX = (v1.x + v2.x) / 2;
  const midY = (v1.y + v2.y) / 2;

  // Ensure outward normal is perpendicular to the coastal edge and points away from board center
  const boardCx = (state.cssSize?.width || 0) / 2;
  const boardCy = (state.cssSize?.height || 0) / 2;
  let ox = nx;
  let oy = ny;
  if (!Number.isFinite(ox) || !Number.isFinite(oy) || Math.hypot(ox, oy) < 1e-6) {
    ox = -ty;
    oy = tx;
  } else {
    const dotT = ox * tx + oy * ty;
    ox -= dotT * tx;
    oy -= dotT * ty;
    const nLen = Math.hypot(ox, oy) || 1;
    ox /= nLen;
    oy /= nLen;
  }
  if (ox * (midX - boardCx) + oy * (midY - boardCy) < 0) {
    ox = -ox;
    oy = -oy;
  }

  // Gap between the coastal edge and the pentagon base
  const gap = Math.max(4, radius * 0.12);
  const baseX = midX + ox * gap;
  const baseY = midY + oy * gap;

  // Pentagon: 60° base angles, 150° shoulders, 120° peak
  const L = Math.min(edgeLen * 0.78, radius * 0.92);
  const scale = L / 10;
  const sqrt3 = Math.sqrt(3);

  const localPts = [
    { u: -5 * scale, v: 0 },                 // A (60°)
    { u:  5 * scale, v: 0 },                 // B (60°)
    { u:  3 * scale, v: 2 * sqrt3 * scale }, // C (150°)
    { u:  0,         v: 3 * sqrt3 * scale }, // D (120°)
    { u: -3 * scale, v: 2 * sqrt3 * scale }, // E (150°)
  ];

  const points = localPts.map((pt) => ({
    x: baseX + tx * pt.u + ox * pt.v,
    y: baseY + ty * pt.u + oy * pt.v,
  }));

  const anchor = { x: midX, y: midY };
  const baseCenter = { x: baseX, y: baseY };
  const centerV = 1.65 * sqrt3 * scale;
  const center = {
    x: baseX + ox * centerV,
    y: baseY + oy * centerV,
  };

  return {
    points,
    center,
    anchor,
    baseCenter,
    gap,
    midX,
    midY,
    tx,
    ty,
    ox,
    oy,
    baseWidth: L,
    height: 3 * sqrt3 * scale,
  };
}

/**
 * @param {number} px
 * @param {number} py
 * @returns {HexTile|null}
 */
function findClickedHexTile(px, py) {
  return (
      getBoardHexTiles().find((hexTile) =>
          isPointInPolygon(px, py, geHexVertices(hexTile))
      ) || null
  );
}

/**
 * @param {number} px
 * @param {number} py
 * @returns {Harbor|null}
 */
function findClickedHarbor(px, py) {
  const harbors = getBoardHarbors();
  for (let i = harbors.length - 1; i >= 0; i--) {
    const h = harbors[i];
    if (Array.isArray(h._screenPoly) && h._screenPoly.length >= 3) {
      if (
          h._screenX !== undefined &&
          h._screenR !== undefined &&
          Math.hypot(px - h._screenX, py - h._screenY) > h._screenR * 1.8
      ) {
        continue;
      }
      if (isPointInPolygon(px, py, h._screenPoly)) return h;
      continue;
    }
    if (h._screenX === undefined) continue;
    if (Math.hypot(px - h._screenX, py - h._screenY) <= h._screenR * 1.15) {
      return h;
    }
  }
  return null;
}

/**
 * @param {number} px
 * @param {number} py
 * @param {number} [threshold=10]
 * @returns {Intersection|null}
 */
function findClickedIntersection(px, py, threshold = 10) {
  let closest = null;
  let minDist = threshold;

  for (const intersection of getBoardIntersections()) {
    const dist = Math.hypot(px - intersection.x, py - intersection.y);
    if (dist < minDist) {
      minDist = dist;
      closest = intersection;
    }
  }
  return closest;
}

/**
 * @param {number} px
 * @param {number} py
 * @param {number} [threshold=9]
 * @returns {Path|null}
 */
function findClickedPath(px, py, threshold = 9) {
  let closest = null;
  let minDist = threshold;

  for (const path of getBoardPaths()) {
    const endpoints = getPathEndpoints(path);
    if (!endpoints) continue;

    const dist = pointToSegmentDistance(
      px,
      py,
      endpoints.start.x,
      endpoints.start.y,
      endpoints.end.x,
      endpoints.end.y
    );
    if (dist < minDist) {
      minDist = dist;
      closest = path;
    }
  }
  return closest;
}

// ============================================================================
// RENDERING & UI UPDATES
// background first, foreground last
// HexTile → Path → Intersection → Harbor
// ============================================================================

function renderCanvas() {
  const { canvas, ctx } = dom;
  if (!state.boardData || !canvas || !ctx) return;

  const { width: cssWidth, height: cssHeight } = state.cssSize;
  const dpr = window.devicePixelRatio || 1;
  canvas.width = cssWidth * dpr;
  canvas.height = cssHeight * dpr;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, cssWidth, cssHeight);

  const radius = state.boardData.hexRadius ?? state.boardData.radius;

  // Draw hextiles (selected hexTile last so its highlight border sits on top)
  let selectedHexTile = null;
  for (const hexTile of getBoardHexTiles()) {
    if (hexTile.id === state.selectedHexTileId) {
      selectedHexTile = hexTile;
      continue;
    }
    drawSingleHexTile(hexTile, radius, false);
  }

  if (selectedHexTile) {
    drawSingleHexTile(selectedHexTile, radius, true);
  }

  // Draw deduplicated paths (selected path last so its highlight sits on top)
  let selectedPath = null;
  for (const path of getBoardPaths()) {
    if (path.id === state.selectedPathId) {
      selectedPath = path;
      continue;
    }
    drawSinglePath(path, radius, false);
  }

  if (selectedPath) {
    drawSinglePath(selectedPath, radius, true);
  }

  // Draw deduplicated intersections (selected intersection last so its highlight sits on top)
  let selectedIntersection = null;
  for (const intersection of getBoardIntersections()) {
    if (intersection.id === state.selectedIntersectionId) {
      selectedIntersection = intersection;
      continue;
    }
    drawSingleIntersection(intersection, radius, false);
  }

  if (selectedIntersection) {
    drawSingleIntersection(selectedIntersection, radius, true);
  }

  // Draw harbors linked to COASTAL paths via harbor.edgeId
  for (const harbor of getBoardHarbors()) {
    drawSingleHarbor(harbor, radius, harbor.id === state.selectedHarborId);
  }
}

/**
 * @param {HexTile} hexTile
 * @param {number} radius
 * @param {boolean} isSelected
 */
function drawSingleHexTile(hexTile, radius, isSelected) {
  const { ctx } = dom;
  if (!ctx) return;

  const vertices = geHexVertices(hexTile);
  if (vertices.length < 3) return;

  const style = TERRAIN_STYLES[hexTile.terrain] || {
    fill: BOARD_COLORS.terrainDefaultFill,
    label: hexTile.terrain,
  };

  ctx.save();
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";

  // Hex polygon fill & selection highlight
  ctx.beginPath();
  vertices.forEach((pt, idx) => {
    if (idx === 0) ctx.moveTo(pt.x, pt.y);
    else ctx.lineTo(pt.x, pt.y);
  });
  ctx.closePath();

  ctx.fillStyle = style.fill;
  ctx.fill();

  if (isSelected) {
    ctx.lineWidth = Math.max(3, radius * 0.1);
    ctx.strokeStyle = BOARD_COLORS.hexSelectedStroke;
    ctx.stroke();
  }

  // Number token chit
  if (hexTile.numberToken != null) {
    const chitRadius = radius * 0.34;
    ctx.beginPath();
    ctx.arc(
      hexTile.centerX,
      hexTile.centerY - radius * 0.06,
      chitRadius,
      0,
      Math.PI * 2
    );
    ctx.fillStyle = BOARD_COLORS.tokenChitFill;
    ctx.fill();
    ctx.lineWidth = 1.5;
    ctx.strokeStyle = BOARD_COLORS.tokenChitStroke;
    ctx.stroke();

    const isHighProbability = hexTile.numberToken === 6 || hexTile.numberToken === 8;
    ctx.fillStyle = isHighProbability
      ? BOARD_COLORS.tokenTextHighProb
      : BOARD_COLORS.tokenTextNormal;
    ctx.font = `bold ${Math.max(10, Math.round(radius * 0.34))}px system-ui, sans-serif`;
    ctx.fillText(
      String(hexTile.numberToken),
      hexTile.centerX,
      hexTile.centerY - radius * 0.05
    );
  }

  // 3. Terrain label
  ctx.fillStyle = BOARD_COLORS.hexLabelText;
  ctx.font = `bold ${Math.max(8, Math.round(radius * 0.19))}px system-ui, sans-serif`;
  ctx.fillText(
    style.label.toUpperCase(),
    hexTile.centerX,
    hexTile.centerY + radius * 0.48
  );

  ctx.restore();
}

/**
 * @param {Path} path
 * @param {number} radius
 * @param {boolean} isSelected
 * @param {boolean} [isHovered=false]
 */
function drawSinglePath(path, radius, isSelected, isHovered = false) {
  const { ctx } = dom;
  const endpoints = getPathEndpoints(path);
  if (!ctx || !endpoints) return;

  const style = PATH_STYLES[path.type] || PATH_STYLES.INLAND;

  ctx.save();
  ctx.beginPath();
  ctx.moveTo(endpoints.start.x, endpoints.start.y);
  ctx.lineTo(endpoints.end.x, endpoints.end.y);

  if (isSelected) {
    ctx.lineWidth = Math.max(4, radius * 0.12);
    ctx.strokeStyle = style.selected;
  } else if (isHovered) {
    ctx.lineWidth = Math.max(3, radius * (style.widthFactor + 0.03));
    ctx.strokeStyle = style.hover;
  } else {
    ctx.lineWidth = Math.max(1.5, radius * style.widthFactor);
    ctx.strokeStyle = style.stroke;
  }

  ctx.lineCap = "round";
  ctx.stroke();
  ctx.restore();
}

/**
 * @param {Intersection} intersection
 * @param {number} radius
 * @param {boolean} isSelected
 */
function drawSingleIntersection(intersection, radius, isSelected) {
  const { ctx } = dom;
  if (!ctx) return;

  const markerRadius = isSelected
      ? Math.max(6, radius * 0.16)
      : Math.max(2.5, radius * 0.065);

  ctx.save();
  ctx.beginPath();
  ctx.arc(intersection.x, intersection.y, markerRadius, 0, Math.PI * 2);

  if (isSelected) {
    ctx.fillStyle = BOARD_COLORS.intersectionSelectedFill;
    ctx.fill();
    ctx.lineWidth = 2.5;
    ctx.strokeStyle = BOARD_COLORS.intersectionSelectedStroke;
    ctx.stroke();
  } else {
    ctx.fillStyle = BOARD_COLORS.intersectionFill;
    ctx.fill();
  }

  ctx.restore();
}

/**
 * @param {Harbor} harbor
 * @param {number} radius
 * @param {boolean} isSelected
 */
function drawSingleHarbor(harbor, radius, isSelected) {
  const { ctx } = dom;
  const path = state.pathMap.get(harbor.edgeId);
  if (!ctx || !path) return;

  const endpoints = getPathEndpoints(path);
  if (!endpoints) return;

  const style = HARBOR_STYLES[harbor.type] || HARBOR_STYLES.GENERIC;
  const { start: v1, end: v2 } = endpoints;
  const midX = (v1.x + v2.x) / 2;
  const midY = (v1.y + v2.y) / 2;

  const adjacentHexTiles = (path.adjacentHexTileIds || [])
    .map((id) => state.hexTileMap.get(id))
    .filter(Boolean);
  const landHexTile =
    adjacentHexTiles.find((t) => t.terrain !== "SEA") || adjacentHexTiles[0];

  const refX = landHexTile ? landHexTile.centerX : state.cssSize.width / 2;
  const refY = landHexTile ? landHexTile.centerY : state.cssSize.height / 2;
  const nx = midX - refX;
  const ny = midY - refY;

  const { points, center, baseWidth, height } = getHarborPolygon(
      v1,
      v2,
      nx,
      ny,
      radius
  );

  harbor._screenPoly = points;
  harbor._screenX = center.x;
  harbor._screenY = center.y;
  harbor._screenR = Math.max(baseWidth, height) * 0.6;

  ctx.save();
  ctx.beginPath();
  points.forEach((pt, idx) => {
    if (idx === 0) ctx.moveTo(pt.x, pt.y);
    else ctx.lineTo(pt.x, pt.y);
  });
  ctx.closePath();

  ctx.fillStyle = style.fill;
  ctx.fill();
  ctx.lineWidth = isSelected ? 3 : 1.75;
  ctx.strokeStyle = isSelected
    ? BOARD_COLORS.harborSelectedStroke
    : BOARD_COLORS.harborStroke;
  ctx.stroke();

  const ratioText = style.ratio;
  const resourceText = (style.label || "?").toUpperCase();
  const maxTextWidth = Math.max(12, baseWidth * 0.56);

  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.fillStyle = style.text;

  // 1. Ratio
  let ratioPx = Math.max(8, Math.round(radius * 0.17));
  ctx.font = `800 ${ratioPx}px system-ui, sans-serif`;
  const ratioW = ctx.measureText(ratioText).width;
  if (ratioW > maxTextWidth && ratioW > 0) {
    ratioPx = Math.max(7, Math.floor(ratioPx * (maxTextWidth / ratioW)));
    ctx.font = `800 ${ratioPx}px system-ui, sans-serif`;
  }
  const ratioY = center.y - height * 0.18;
  ctx.fillText(ratioText, center.x, ratioY);

  // 2. Resource label
  let labelPx = Math.max(7, Math.round(radius * 0.125));
  ctx.font = `700 ${labelPx}px system-ui, sans-serif`;
  const labelW = ctx.measureText(resourceText).width;
  if (labelW > maxTextWidth && labelW > 0) {
    labelPx = Math.max(6, Math.floor(labelPx * (maxTextWidth / labelW)));
    ctx.font = `700 ${labelPx}px system-ui, sans-serif`;
  }
  const labelY = ratioY + ratioPx * 0.95;
  ctx.fillText(resourceText, center.x, labelY);

  ctx.restore();
}

function clearAllPaletteButtons() {
  [
    ...dom.terrainButtons,
    ...dom.tokenButtons,
    ...dom.harborButtons,
  ].forEach((btn) => btn.classList.remove("active"));
}

function isClearTokenValue(rawToken) {
  const normalized = (rawToken || "").trim().toLowerCase();
  return ["", "clear", "none", "null"].includes(normalized);
}

/**
 * @param {BoardSelection} [selection]
 */
function updateSelection({
                           hexTile = null,
                           path = null,
                           intersection = null,
                           harbor = null,
                         } = {}) {
  clearAllPaletteButtons();

  if (harbor) {
    const path = state.pathMap.get(harbor.edgeId) || null;

    const intersectionIds =
        Array.isArray(harbor.intersectionIds) && harbor.intersectionIds.length
        ? harbor.intersectionIds
        : path
          ? [path.startIntersectionId, path.endIntersectionId].filter(
                (id) => id != null
            )
          : [];

    const touchingHexTiles = getTouchingHexTilesForIntersections(
        intersectionIds,
        path?.adjacentHexTileIds
    );

    const terrainText = touchingHexTiles.length
                        ? touchingHexTiles
                            .map((t) => {
                              const token = t.numberToken != null ? ` ${t.numberToken}` : "";
                              return `#${t.id} ${t.terrain}${token}`;
                            })
                            .join(", ")
                        : "None";

    const intersectionsText = intersectionIds.length
                              ? `[${intersectionIds.join(", ")}]`
                              : "[]";

    dom.selectedHexTileInfo.textContent = `Harbor #${harbor.id} ${harbor.type} | Path #${harbor.edgeId} | Intersections ${intersectionsText} | HexTiles [${terrainText}]`;

    dom.harborButtons.forEach((btn) => {
      const isMatch = btn.dataset.harbor === harbor.type;
      btn.classList.toggle("active", isMatch);
      if (isMatch) state.brushHarbor = harbor.type;
    });
    return;
  }

  if (intersection) {
    const touchingHexTiles = (intersection.adjacentHexTileIds || [])
        .map((id) => state.hexTileMap.get(id))
        .filter(Boolean);

    const terrainText = touchingHexTiles.length
                        ? touchingHexTiles
                            .map((t) => {
                              const token = t.numberToken != null ? ` ${t.numberToken}` : "";
                              return `#${t.id} ${t.terrain}${token}`;
                            })
                            .join(", ")
                        : "None";

    const pathsText = (intersection.adjacentPathIds || []).join(", ");

    const linkedMap = new Map();
    for (const h of getBoardHarbors()) {
      if (
          Array.isArray(h.intersectionIds) &&
          h.intersectionIds.includes(intersection.id)
      ) {
        linkedMap.set(h.id, h);
      }
    }
    for (const pathId of intersection.adjacentPathIds || []) {
      const h = state.pathMap.get(pathId)?.harbor;
      if (h && !linkedMap.has(h.id)) {
        linkedMap.set(h.id, h);
      }
    }

    const linkedHarbors = [...linkedMap.values()];
    const harborText = linkedHarbors.length
                       ? ` | ${linkedHarbors.length === 1 ? "Harbor" : "Harbors"}: ${linkedHarbors
            .map((h) => `#${h.id} ${h.type}`)
            .join(", ")}`
                       : "";

    dom.selectedHexTileInfo.textContent = `Intersection #${intersection.id} | HexTiles [${terrainText}] | Paths [${pathsText}]${harborText}`;
    return;
  }

  if (path) {
    const intersectionIds = [
      path.startIntersectionId,
      path.endIntersectionId,
    ].filter((id) => id != null);

    const touchingHexTiles = getTouchingHexTilesForIntersections(
        intersectionIds,
        path.adjacentHexTileIds
    );

    const terrainText = touchingHexTiles.length
                        ? touchingHexTiles
                            .map((t) => {
                              const token = t.numberToken != null ? ` ${t.numberToken}` : "";
                              return `#${t.id} ${t.terrain}${token}`;
                            })
                            .join(", ")
                        : "None";

    const intersectionsText = intersectionIds.length
                              ? `[${intersectionIds.join(", ")}]`
                              : "[]";

    const linkedMap = new Map();
    if (path.harbor) {
      linkedMap.set(path.harbor.id, path.harbor);
    }
    for (const h of getBoardHarbors()) {
      if (h.edgeId === path.id && !linkedMap.has(h.id)) {
        linkedMap.set(h.id, h);
      }
    }

    const linkedHarbors = [...linkedMap.values()];
    const harborText = linkedHarbors.length
                       ? ` | ${linkedHarbors.length === 1 ? "Harbor" : "Harbors"}: ${linkedHarbors
            .map((h) => `#${h.id} ${h.type}`)
            .join(", ")}`
                       : "";

    dom.selectedHexTileInfo.textContent = `Path #${path.id} ${path.type} | HexTiles [${terrainText}] | Intersections ${intersectionsText}${harborText}`;

    if (path.type === "COASTAL" && linkedHarbors.length === 1) {
      const matchType = linkedHarbors[0].type;
      dom.harborButtons.forEach((btn) => {
        const isMatch = btn.dataset.harbor === matchType;
        btn.classList.toggle("active", isMatch);
        if (isMatch) state.brushHarbor = matchType;
      });
    }
    return;
  }

  if (hexTile) {
    const tokenText =
        hexTile.numberToken != null ? `Token ${hexTile.numberToken}` : "No Token";

    const intersectionIds = Array.isArray(hexTile.intersectionIds)
                            ? hexTile.intersectionIds
                            : [];
    const intersectionsText = intersectionIds.length
                              ? `[${intersectionIds.join(", ")}]`
                              : "[]";

    const pathIds = getBoardPaths()
        .filter((p) => (p.adjacentHexTileIds || []).includes(hexTile.id))
        .map((p) => p.id);
    const pathsText = pathIds.length ? `[${pathIds.join(", ")}]` : "[]";

    const linkedMap = new Map();
    for (const h of getBoardHarbors()) {
      const touchesPath = pathIds.includes(h.edgeId);
      const touchesIntersection =
          Array.isArray(h.intersectionIds) &&
          h.intersectionIds.some((id) => intersectionIds.includes(id));
      if (touchesPath || touchesIntersection) {
        linkedMap.set(h.id, h);
      }
    }
    const linkedHarbors = [...linkedMap.values()];
    const harborText = linkedHarbors.length
                       ? ` | ${linkedHarbors.length === 1 ? "Harbor" : "Harbors"}: ${linkedHarbors
            .map((h) => `#${h.id} ${h.type}`)
            .join(", ")}`
                       : "";

    dom.selectedHexTileInfo.textContent = `HexTile #${hexTile.id} ${hexTile.terrain} (${tokenText}) | Axial (${hexTile.q}, ${hexTile.r}) | Paths ${pathsText} | Intersections ${intersectionsText}${harborText}`;

    dom.terrainButtons.forEach((btn) => {
      const isMatch = btn.dataset.terrain === hexTile.terrain;
      btn.classList.toggle("active", isMatch);
      if (isMatch) state.brushTerrain = hexTile.terrain;
    });

    dom.tokenButtons.forEach((btn) => {
      const rawToken = btn.dataset.token;
      const isMatch =
          hexTile.numberToken == null
          ? isClearTokenValue(rawToken)
          : !isClearTokenValue(rawToken) &&
            Number(rawToken) === hexTile.numberToken;
      btn.classList.toggle("active", isMatch);
      if (isMatch) state.brushToken = rawToken;
    });
    return;
  }

  dom.selectedHexTileInfo.textContent =
      "Click a Harbor, Intersection, Path, HexTile to inspect or edit";
}

// ============================================================================
// API & DATA FETCHING
// ============================================================================

async function fetchAndRenderGrid() {
  if (!dom.container) return;

  const rect = dom.container.getBoundingClientRect();
  const width = Math.round(rect.width);
  const height = Math.round(rect.height);

  if (width <= 0 || height <= 0) return;

  const orientation = dom.orientationSelect.value;
  const scenario = dom.scenarioSelect.value;
  const hexRadius = calculateAutoRadius(
    width,
    height,
    orientation,
    scenario
  ).toFixed(2);

  state.activeController?.abort();
  state.activeController = new AbortController();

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
      signal: state.activeController.signal,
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

    renderCanvas();
    const seed = getBoardHexSeed();
    const seedLabel = seed !== null ? `${seed}` : "";

    dom.statusText.textContent = `Seed: ${seedLabel} | ${getBoardHexTiles().length} HexTiles, ${getBoardPaths().length} paths (${width}×${height}px)`;
  } catch (err) {
    if (err.name !== "AbortError") {
      dom.statusText.textContent = `Error: ${err.message}`;
      console.error("Failed to fetch board:", err);
    }
  }
}

function scheduleFetch(delayMs = 0) {
  clearTimeout(state.debounceTimer);
  state.debounceTimer = setTimeout(fetchAndRenderGrid, delayMs);
}

// ============================================================================
// EVENT HANDLERS & LISTENERS
// ============================================================================

function setSidebarOpen(isOpen) {
  if (!dom.sidebar || !dom.menuToggle) return;
  dom.sidebar.classList.toggle("open", isOpen);
  dom.menuToggle.setAttribute("aria-expanded", String(isOpen));
  dom.menuToggle.textContent = isOpen ? "✕ Close" : "☰ Menu";
}

function handleDocumentClick(event) {
  if (!dom.sidebar?.classList.contains("open")) return;
  const target = event.target;
  if (
    target instanceof Node &&
    !dom.sidebar.contains(target) &&
    !dom.menuToggle?.contains(target)
  ) {
    setSidebarOpen(false);
  }
}

function handleMenuToggleClick() {
  const isOpen = dom.sidebar.classList.toggle("open");
  dom.menuToggle.setAttribute("aria-expanded", String(isOpen));
  dom.menuToggle.textContent = isOpen ? "✕ Close" : "☰ Menu";
}

function handleDocumentKeydown(event) {
  if (event.key === "Escape" && dom.sidebar?.classList.contains("open")) {
    setSidebarOpen(false);
    dom.menuToggle?.focus();
  }
}

function setActiveButton(buttons, activeBtn) {
  buttons.forEach((btn) => btn.classList.toggle("active", btn === activeBtn));
}

function handleTerrainButtonClick(event) {
  const btn = event.currentTarget;
  setActiveButton(dom.terrainButtons, btn);
  state.brushTerrain = btn.dataset.terrain;

  const selectedHexTile = getSelectedHexTile();
  if (!selectedHexTile) return;

  selectedHexTile.terrain = state.brushTerrain;
  if (selectedHexTile.terrain === "DESERT" || selectedHexTile.terrain === "SEA") {
    selectedHexTile.numberToken = null;
  }

  updateSelection({ hexTile: selectedHexTile });
  renderCanvas();
}

function handleTokenButtonClick(event) {
  const btn = event.currentTarget;
  setActiveButton(dom.tokenButtons, btn);
  state.brushToken = btn.dataset.token;

  const selectedHexTile = getSelectedHexTile();
  if (!selectedHexTile) return;

  selectedHexTile.numberToken = isClearTokenValue(state.brushToken)
    ? null
    : Number(state.brushToken);

  updateSelection({ hexTile: selectedHexTile });
  renderCanvas();
}

function handleHarborButtonClick(event) {
  const btn = event.currentTarget;
  setActiveButton(dom.harborButtons, btn);
  state.brushHarbor = btn.dataset.harbor;

  // Case 1: Editing an already-selected harbor
  const harbor = getSelectedHarbor();
  if (harbor) {
    if (state.brushHarbor === "NONE" || state.brushHarbor === "REMOVE") {
      removeHarbor(harbor.id);
      state.selectedHarborId = null;
      updateSelection({});
    } else {
      harbor.type = state.brushHarbor;
      updateSelection({ harbor });
    }
    renderCanvas();
    return;
  }

  // Case 2: Attaching, updating, or removing a harbor on a selected COASTAL path
  const path = getSelectedPath();
  if (path?.type !== "COASTAL" || !state.brushHarbor) {
    return;
  }

  if (state.brushHarbor === "NONE" || state.brushHarbor === "REMOVE") {
    if (path.harbor) {
      removeHarbor(path.harbor.id);
      state.selectedHarborId = null;
      updateSelection({ path });
      renderCanvas();
    }
    return;
  }

  if (path.harbor) {
    path.harbor.type = state.brushHarbor;
    state.selectedHarborId = path.harbor.id;
  } else {
    const harbors = getBoardHarbors();
    const nextId =
        harbors.reduce((max, h) => Math.max(max, Number(h.id) || 0), 0) + 1;
    const newHarbor = {
      id: nextId,
      edgeId: path.id,
      type: state.brushHarbor,
      intersectionIds: [path.startIntersectionId, path.endIntersectionId],
    };
    harbors.push(newHarbor);
    state.harborMap.set(newHarbor.id, newHarbor);
    path.harbor = newHarbor;
    state.selectedHarborId = newHarbor.id;
  }

  updateSelection({ harbor: path.harbor });
  renderCanvas();
}

function handleCanvasClick(event) {
  if (!state.boardData || !dom.canvas) return;

  const rect = dom.canvas.getBoundingClientRect();
  const clickX = event.clientX - rect.left;
  const clickY = event.clientY - rect.top;

  // 1. Check harbor badges first (outermost interactive targets)
  const hitHarbor = findClickedHarbor(clickX, clickY);
  if (hitHarbor) {
    const toggleOff = state.selectedHarborId === hitHarbor.id;
    clearSelection();
    state.selectedHarborId = toggleOff ? null : hitHarbor.id;
    updateSelection({ harbor: toggleOff ? null : hitHarbor });
    renderCanvas();
    return;
  }

  // 2. Check deduplicated intersections (vertices) second
  const hitIntersection = findClickedIntersection(clickX, clickY);
  if (hitIntersection) {
    const toggleOff = state.selectedIntersectionId === hitIntersection.id;
    clearSelection();
    state.selectedIntersectionId = toggleOff ? null : hitIntersection.id;
    updateSelection({ intersection: toggleOff ? null : hitIntersection });
    renderCanvas();
    return;
  }

  // 3. Check deduplicated paths (edges) second
  const hitPath = findClickedPath(clickX, clickY);
  if (hitPath) {
    const toggleOff = state.selectedPathId === hitPath.id;
    clearSelection();
    state.selectedPathId = toggleOff ? null : hitPath.id;
    updateSelection({ path: toggleOff ? null : hitPath });
    renderCanvas();
    return;
  }

  // 4. Check HexTiles third
  const hitHexTile = findClickedHexTile(clickX, clickY);
  if (hitHexTile) {
    const toggleOff = state.selectedHexTileId === hitHexTile.id;
    clearSelection();
    state.selectedHexTileId = toggleOff ? null : hitHexTile.id;
    updateSelection({ hexTile: toggleOff ? null : hitHexTile });
  } else {
    clearSelection();
    updateSelection({});
  }

  renderCanvas();
}

function handleShuffleClick() {
  state.seed = Date.now();
  scheduleFetch(0);
}

// --- Event Listener Bindings ---
dom.menuToggle?.addEventListener("click", handleMenuToggleClick);
dom.terrainButtons.forEach((btn) => btn.addEventListener("click", handleTerrainButtonClick));
dom.tokenButtons.forEach((btn) => btn.addEventListener("click", handleTokenButtonClick));
dom.harborButtons.forEach((btn) => btn.addEventListener("click", handleHarborButtonClick));
dom.canvas?.addEventListener("click", handleCanvasClick);
dom.orientationSelect?.addEventListener("change", () => scheduleFetch(0));
dom.scenarioSelect?.addEventListener("change", () => scheduleFetch(0));
dom.shuffleBtn?.addEventListener("click", handleShuffleClick);
document.addEventListener("click", handleDocumentClick);
document.addEventListener("keydown", handleDocumentKeydown);

// ============================================================================
// INITIALIZATION
// ============================================================================

if (dom.container) {
  const resizeObserver = new ResizeObserver(() => scheduleFetch(10));
  resizeObserver.observe(dom.container);
}
