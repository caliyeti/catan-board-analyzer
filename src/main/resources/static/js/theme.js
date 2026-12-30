// ============================================================================
// CSS THEME & COLOR TOKENS (from css/colors.css)
// ============================================================================

/**
 * Creates a reader function for CSS custom properties defined on `:root`.
 *
 * @returns {CssColorReader}
 */
export function createCssColorReader() {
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
export function getTerrainStylesFromCss(read) {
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
export function getHarborStylesFromCss(read) {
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
export function getPathStylesFromCss(read) {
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
export function getBoardColorsFromCss(read) {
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
 * Reads all board and palette color tokens from `css/colors.css`.
 *
 * @returns {Theme}
 */
export function loadThemeFromCss() {
  const read = createCssColorReader();
  return {
    terrains: getTerrainStylesFromCss(read),
    harbors: getHarborStylesFromCss(read),
    paths: getPathStylesFromCss(read),
    board: getBoardColorsFromCss(read),
  };
}

/** @type {Theme} */
export const THEME = loadThemeFromCss();

/** @type {Object.<TerrainType, TerrainStyle>} */
export const TERRAIN_STYLES = THEME.terrains;

/** @type {Object.<HarborType, HarborStyle>} */
export const HARBOR_STYLES = THEME.harbors;

/** @type {Object.<PathType, PathStyle>} */
export const PATH_STYLES = THEME.paths;

/** @type {BoardColors} */
export const BOARD_COLORS = THEME.board;
