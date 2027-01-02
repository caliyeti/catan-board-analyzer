import {
  state,
  getBoardHexTiles,
  getBoardHarbors,
  getBoardIntersections,
  getBoardPaths,
  getHexVertices,
  getPathEndpoints,
} from "./board-state.js";

// ============================================================================
// GEOMETRY & HIT-TESTING
// foreground first, background last
// Harbor → Intersection → Path → HexTile
// ============================================================================

/** @type {number} */
export const PADDING = 24;

/**
 * Returns the official CATAN probability pip count (`1`–`5`) for a dice-roll
 * number token (`2`–`12`, excluding `7`), or `0` for non-producing or invalid
 * values.
 *
 * @param {number|string|null|undefined} numberToken
 * @returns {number}
 */
export function getPipsForNumber(numberToken) {
  if (numberToken == null || numberToken === "") return 0;
  const n = Number(numberToken);
  if (!Number.isInteger(n) || n < 2 || n > 12 || n === 7) return 0;
  return 6 - Math.abs(7 - n);
}

/**
 * Computes the circular number-disc geometry, number vertical offset, and
 * evenly spaced probability pip dot coordinates scaled proportionally to
 * `radius`.
 *
 * @param {number} centerX
 * @param {number} centerY
 * @param {number} radius
 * @param {number|string|null|undefined} numberToken
 * @returns {NumberDiscLayout}
 */
export function getNumberDiscLayout(centerX, centerY, radius, numberToken) {
  const chitCenterX = centerX;
  const chitCenterY = centerY - radius * 0.06;
  const chitRadius = radius * 0.36;
  const pipCount = getPipsForNumber(numberToken);
  const fontSize = Math.max(9, Math.round(radius * 0.32));
  const numberY = pipCount > 0 ? chitCenterY - chitRadius * 0.18 : chitCenterY;
  const pipY = chitCenterY + chitRadius * 0.48;
  const pipRadius = Math.max(0.9, Math.min(3.2, chitRadius * 0.115));
  const maxRowHalfSpan = Math.max(0, chitRadius * 0.72 - pipRadius);
  const idealSpacing = chitRadius * 0.3;
  const pipSpacing =
    pipCount > 1
      ? Math.min(idealSpacing, (maxRowHalfSpan * 2) / (pipCount - 1))
      : 0;
  const startX = chitCenterX - ((pipCount - 1) * pipSpacing) / 2;

  /** @type {Point2D[]} */
  const pipPoints = [];
  for (let i = 0; i < pipCount; i++) {
    pipPoints.push({ x: startX + i * pipSpacing, y: pipY });
  }

  return {
    chitCenterX,
    chitCenterY,
    chitRadius,
    fontSize,
    numberY,
    pipCount,
    pipRadius,
    pipY,
    pipPoints,
  };
}

/**
 * Calculates an automatic hex radius that fits the selected board scenario and
 * orientation within the given viewport dimensions.
 *
 * @param {number} width
 * @param {number} height
 * @param {BoardOrientation|string} orientation
 * @param {string|number} scenario
 * @returns {number}
 */
export function calculateAutoRadius(width, height, orientation, scenario) {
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

/**
 * Chooses the board orientation (`pointy` or `flat`) that maximizes the usable
 * hex radius for the given canvas dimensions and scenario, falling back to
 * `pointy` on ties.
 *
 * @param {number} canvasWidth
 * @param {number} canvasHeight
 * @param {string|number} scenario
 * @returns {BoardOrientation}
 */
export function resolveBestFitOrientation(canvasWidth, canvasHeight, scenario) {
  const pointyRadius = calculateAutoRadius(
    canvasWidth,
    canvasHeight,
    "pointy",
    scenario
  );
  const flatRadius = calculateAutoRadius(
    canvasWidth,
    canvasHeight,
    "flat",
    scenario
  );
  return flatRadius > pointyRadius ? "flat" : "pointy";
}

/**
 * Resolves a dropdown orientation option (`best-fit`, `pointy`, or `flat`) into
 * a concrete {@link BoardOrientation}.
 *
 * @param {OrientationOption|string} selectedOrientation
 * @param {number} canvasWidth
 * @param {number} canvasHeight
 * @param {string|number} scenario
 * @returns {BoardOrientation}
 */
export function resolveOrientation(
  selectedOrientation,
  canvasWidth,
  canvasHeight,
  scenario
) {
  if (selectedOrientation === "best-fit" || selectedOrientation === "auto") {
    return resolveBestFitOrientation(canvasWidth, canvasHeight, scenario);
  }
  return selectedOrientation === "flat" ? "flat" : "pointy";
}

/**
 * Ray-casting point-in-polygon hit test.
 *
 * @param {number} px
 * @param {number} py
 * @param {Point2D[]} vertices
 * @returns {boolean}
 */
export function isPointInPolygon(px, py, vertices) {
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

/**
 * Computes the shortest Euclidean distance from a point to a line segment.
 *
 * @param {number} px
 * @param {number} py
 * @param {number} x1
 * @param {number} y1
 * @param {number} x2
 * @param {number} y2
 * @returns {number}
 */
export function pointToSegmentDistance(px, py, x1, y1, x2, y2) {
  const dx = x2 - x1;
  const dy = y2 - y1;
  const lenSq = dx * dx + dy * dy;
  if (lenSq === 0) return Math.hypot(px - x1, py - y1);

  const t = Math.max(0, Math.min(1, ((px - x1) * dx + (py - y1) * dy) / lenSq));
  return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
}

/**
 * Computes the screen-space pentagon geometry for a harbor attached to a coastal edge.
 *
 * @param {Point2D} v1
 * @param {Point2D} v2
 * @param {number} nx
 * @param {number} ny
 * @param {number} radius
 * @param {Point2D} [boardCenter]
 * @returns {HarborPolygon}
 */
export function getHarborPolygon(v1, v2, nx, ny, radius, boardCenter) {
  const edgeDx = v2.x - v1.x;
  const edgeDy = v2.y - v1.y;
  const edgeLen = Math.hypot(edgeDx, edgeDy) || 1;
  const tx = edgeDx / edgeLen;
  const ty = edgeDy / edgeLen;

  const midX = (v1.x + v2.x) / 2;
  const midY = (v1.y + v2.y) / 2;

  // Ensure outward normal is perpendicular to the coastal edge and points away from board center
  const boardCx = boardCenter?.x ?? (state.cssSize?.width || 0) / 2;
  const boardCy = boardCenter?.y ?? (state.cssSize?.height || 0) / 2;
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
export function findClickedHexTile(px, py) {
  return (
    getBoardHexTiles().find((hexTile) =>
      isPointInPolygon(px, py, getHexVertices(hexTile))
    ) || null
  );
}

/**
 * @param {number} px
 * @param {number} py
 * @returns {Harbor|null}
 */
export function findClickedHarbor(px, py) {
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
export function findClickedIntersection(px, py, threshold = 10) {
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
export function findClickedPath(px, py, threshold = 9) {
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
