import {
  TERRAIN_STYLES,
  HARBOR_STYLES,
  PATH_STYLES,
  BOARD_COLORS,
} from "./theme.js";
import {
  state,
  getBoardHexTiles,
  getBoardPaths,
  getBoardIntersections,
  getBoardHarbors,
  getHexVertices,
  getPathEndpoints,
} from "./board-state.js";
import { getHarborPolygon, getNumberDiscLayout } from "./geometry.js";

// ============================================================================
// CANVAS RENDERING
// background first, foreground last
// HexTile → Path → Intersection → Harbor
// ============================================================================

/**
 * Renders the full Catan board onto the provided `<canvas>` and 2D context.
 *
 * @param {HTMLCanvasElement|null} canvas
 * @param {CanvasRenderingContext2D|null|undefined} ctx
 */
export function renderCanvas(canvas, ctx) {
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
    drawSingleHexTile(ctx, hexTile, radius, false);
  }

  if (selectedHexTile) {
    drawSingleHexTile(ctx, selectedHexTile, radius, true);
  }

  // Draw deduplicated paths (selected path last so its highlight sits on top)
  let selectedPath = null;
  for (const path of getBoardPaths()) {
    if (path.id === state.selectedPathId) {
      selectedPath = path;
      continue;
    }
    drawSinglePath(ctx, path, radius, false);
  }

  if (selectedPath) {
    drawSinglePath(ctx, selectedPath, radius, true);
  }

  // Draw deduplicated intersections (selected intersection last so its highlight sits on top)
  let selectedIntersection = null;
  for (const intersection of getBoardIntersections()) {
    if (intersection.id === state.selectedIntersectionId) {
      selectedIntersection = intersection;
      continue;
    }
    drawSingleIntersection(ctx, intersection, radius, false);
  }

  if (selectedIntersection) {
    drawSingleIntersection(ctx, selectedIntersection, radius, true);
  }

  // Draw harbors linked to COASTAL paths via harbor.edgeId
  for (const harbor of getBoardHarbors()) {
    drawSingleHarbor(ctx, harbor, radius, harbor.id === state.selectedHarborId);
  }
}

/**
 * @param {CanvasRenderingContext2D|null|undefined} ctx
 * @param {HexTile} hexTile
 * @param {number} radius
 * @param {boolean} isSelected
 */
export function drawSingleHexTile(ctx, hexTile, radius, isSelected) {
  if (!ctx) return;

  const vertices = getHexVertices(hexTile);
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

  // Number token chit with official probability pips
  if (hexTile.numberToken != null) {
    const disc = getNumberDiscLayout(
      hexTile.centerX,
      hexTile.centerY,
      radius,
      hexTile.numberToken
    );

    ctx.beginPath();
    ctx.arc(disc.chitCenterX, disc.chitCenterY, disc.chitRadius, 0, Math.PI * 2);
    ctx.fillStyle = BOARD_COLORS.tokenChitFill;
    ctx.fill();
    ctx.lineWidth = 1.5;
    ctx.strokeStyle = BOARD_COLORS.tokenChitStroke;
    ctx.stroke();

    const isHighProbability =
      hexTile.numberToken === 6 || hexTile.numberToken === 8;
    ctx.fillStyle = isHighProbability
      ? BOARD_COLORS.tokenTextHighProb
      : BOARD_COLORS.tokenTextNormal;
    ctx.font = `bold ${disc.fontSize}px system-ui, sans-serif`;
    ctx.fillText(String(hexTile.numberToken), disc.chitCenterX, disc.numberY);

    for (const pt of disc.pipPoints) {
      ctx.beginPath();
      ctx.arc(pt.x, pt.y, disc.pipRadius, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  // Terrain label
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
 * @param {CanvasRenderingContext2D|null|undefined} ctx
 * @param {Path} path
 * @param {number} radius
 * @param {boolean} isSelected
 * @param {boolean} [isHovered=false]
 */
export function drawSinglePath(ctx, path, radius, isSelected, isHovered = false) {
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
 * @param {CanvasRenderingContext2D|null|undefined} ctx
 * @param {Intersection} intersection
 * @param {number} radius
 * @param {boolean} isSelected
 */
export function drawSingleIntersection(ctx, intersection, radius, isSelected) {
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
 * @param {CanvasRenderingContext2D|null|undefined} ctx
 * @param {Harbor} harbor
 * @param {number} radius
 * @param {boolean} isSelected
 */
export function drawSingleHarbor(ctx, harbor, radius, isSelected) {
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
