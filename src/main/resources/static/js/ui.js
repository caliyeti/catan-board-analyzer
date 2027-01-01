import {
  state,
  clearSelection,
  computeBoardDiff,
  computePoolDiff,
  normalizeBoardGenerationRestrictions,
  restoreTerrainsFromSnapshot,
  restoreTokensFromSnapshot,
  restoreHarborsFromSnapshot,
  restoreBoardFromSnapshot,
  rebuildLookupMaps,
  getBoardHexSeed,
  getBoardHexTiles,
  getBoardPaths,
  getBoardHarbors,
  getTouchingHexTilesForIntersections,
  removeHarbor,
  getSelectedHexTile,
  getSelectedPath,
  getSelectedHarbor,
  getSelectedIntersection,
} from "./board-state.js";
import {
  findClickedHarbor,
  findClickedIntersection,
  findClickedPath,
  findClickedHexTile,
} from "./geometry.js";
import { renderCanvas } from "./board-renderer.js";

// ============================================================================
// DOM ELEMENTS
// ============================================================================

const canvas = /** @type {HTMLCanvasElement|null} */ (document.getElementById("board"));

/** @type {DomElements} */
export const dom = {
  // Layout & Navigation
  menuToggle: document.getElementById("menu-toggle"),
  sidebar: document.getElementById("sidebar"),

  // Canvas & Context
  container: document.getElementById("canvas-container"),
  canvas,
  ctx: canvas?.getContext("2d"),

  // Board Controls & Status
  orientationSelect: /** @type {HTMLSelectElement|null} */ (
    document.getElementById("orientation-select")
  ),
  scenarioSelect: /** @type {HTMLSelectElement|null} */ (
    document.getElementById("scenario-select")
  ),
  seedInput: /** @type {HTMLInputElement|null} */ (
    document.getElementById("seed-input")
  ),
  seedClearBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("seed-clear-btn")
  ),
  seedError: document.getElementById("seed-error"),
  restrictionsSection: /** @type {HTMLDetailsElement|null} */ (
    document.getElementById("restrictions-section")
  ),
  boardGenerationRestrictionCheckboxes: document.querySelectorAll(
    ".board-generation-restriction-checkbox"
  ),
  activeSeedValue: document.getElementById("active-seed-value"),
  copySeedBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("copy-seed-btn")
  ),
  shuffleBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("shuffle-btn")
  ),
  selectedHexTileInfo: document.getElementById("selected-tile-info"),
  statusText: document.getElementById("status-text"),

  // Collapsible Modify Board Sections
  modifyBoardSection: /** @type {HTMLDetailsElement|null} */ (
    document.getElementById("modify-board-section")
  ),
  modifiedBadge: document.getElementById("modified-badge"),
  modifyActions: document.getElementById("modify-actions"),
  resetBoardBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("reset-board-btn")
  ),
  restoreTerrainBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("restore-terrain-btn")
  ),
  restoreTokensBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("restore-tokens-btn")
  ),
  restoreHarborsBtn: /** @type {HTMLButtonElement|null} */ (
    document.getElementById("restore-harbors-btn")
  ),
  poolStatus: document.getElementById("pool-status"),
  poolStatusLabel: document.getElementById("pool-status-label"),
  poolMismatchCount: document.getElementById("pool-mismatch-count"),
  poolMismatchList: document.getElementById("pool-mismatch-list"),
  modifyBoardHint: document.getElementById("modify-board-hint"),
  modifyTerrainSection: /** @type {HTMLDetailsElement|null} */ (
    document.getElementById("modify-terrain-section")
  ),
  modifyTokenSection: /** @type {HTMLDetailsElement|null} */ (
    document.getElementById("modify-token-section")
  ),
  modifyHarborSection: /** @type {HTMLDetailsElement|null} */ (
    document.getElementById("modify-harbor-section")
  ),
  modifyHarborSummary: document.getElementById("modify-harbor-summary"),
  removeHarborBtn: /** @type {HTMLButtonElement|null} */ (
    document.querySelector('.harbor-btn[data-harbor="NONE"]')
  ),

  // Tool Palettes
  terrainButtons: document.querySelectorAll(".terrain-btn"),
  tokenButtons: document.querySelectorAll(".token-btn"),
  harborButtons: document.querySelectorAll(".harbor-btn"),
};

// ============================================================================
// SEED VALIDATION & DISPLAY HELPERS
// ============================================================================

/** @type {number} */
export const MAX_SEED_LENGTH = 128;

/** @type {number|null} */
let copyResetTimer = null;

/**
 * Collects all currently checked `.board-generation-restriction-checkbox`
 * values as a sorted, deduplicated list of {@link BoardGenerationRestriction}
 * keys.
 *
 * @returns {string[]}
 */
export function getSelectedBoardGenerationRestrictions() {
  const enabled = [];
  dom.boardGenerationRestrictionCheckboxes.forEach((checkbox) => {
    const key = checkbox.dataset.boardGenerationRestriction;
    if (checkbox.checked && key) {
      enabled.push(key);
    }
  });
  return normalizeBoardGenerationRestrictions(enabled);
}

/**
 * Synchronizes every `.board-generation-restriction-checkbox` element's checked
 * state to match the provided list of enabled {@link BoardGenerationRestriction}
 * keys.
 *
 * @param {Iterable<string>|null|undefined} restrictions
 */
export function applyBoardGenerationRestrictionsToCheckboxes(restrictions) {
  const enabledSet = new Set(normalizeBoardGenerationRestrictions(restrictions));
  dom.boardGenerationRestrictionCheckboxes.forEach((checkbox) => {
    const key = (checkbox.dataset.boardGenerationRestriction || "")
      .trim()
      .toUpperCase();
    checkbox.checked = Boolean(key) && enabledSet.has(key);
  });
}

/**
 * Validates and normalizes a raw seed input string (numeric or arbitrary text)
 * up to {@link MAX_SEED_LENGTH} characters. Empty/blank input is valid and
 * yields `{ valid: true, seed: null, error: null }`.
 *
 * @param {string|null|undefined} rawValue
 * @returns {SeedParseResult}
 */
export function parseSeedInput(rawValue) {
  const trimmed = (rawValue ?? "").trim();
  if (trimmed === "") {
    return { valid: true, seed: null, error: null };
  }

  if (trimmed.length > MAX_SEED_LENGTH) {
    return {
      valid: false,
      seed: null,
      error: `Seed must be ${MAX_SEED_LENGTH} characters or fewer.`,
    };
  }

  return { valid: true, seed: trimmed, error: null };
}

/**
 * Generates a fresh timestamp-based seed string distinct from `previousSeed`.
 *
 * @param {string|number|null} [previousSeed=null]
 * @returns {string}
 */
export function generateRandomSeed(previousSeed = null) {
  let candidate = BigInt(Date.now());
  if (previousSeed != null && candidate.toString() === String(previousSeed)) {
    candidate += 1n;
  }
  return candidate.toString();
}

/**
 * Shows or clears the inline seed validation message and invalid input state.
 *
 * @param {string|null} message
 */
export function setSeedError(message) {
  if (dom.seedError) {
    dom.seedError.textContent = message || "";
    dom.seedError.hidden = !message;
  }
  if (dom.seedInput) {
    dom.seedInput.classList.toggle("invalid", Boolean(message));
    if (message) {
      dom.seedInput.setAttribute("aria-invalid", "true");
    } else {
      dom.seedInput.removeAttribute("aria-invalid");
    }
  }
}

/**
 * Shows the clear (`✕`) button inside the seed input whenever text is present.
 */
export function updateSeedClearButton() {
  if (!dom.seedClearBtn || !dom.seedInput) return;
  dom.seedClearBtn.hidden = dom.seedInput.value.length === 0;
}

/**
 * Renders the sidebar `#status-text` summary including active seed, optional
 * `Modified` marker, board counts, viewport size, and Best Fit label.
 */
export function updateStatusText() {
  if (!dom.statusText || !state.statusMeta) return;
  const { width, height, orientation, selectedOrientation } = state.statusMeta;
  const seed = getBoardHexSeed();
  const seedLabel = seed !== null ? `${seed}` : "";
  const modifiedSuffix = state.isModified ? " | Modified" : "";
  const isBestFit =
    selectedOrientation === "best-fit" || selectedOrientation === "auto";
  const orientationLabel = orientation === "flat" ? "Flat-Top" : "Pointy-Top";
  const bestFitSuffix = isBestFit ? ` | Best Fit (${orientationLabel})` : "";

  dom.statusText.textContent = `Seed: ${seedLabel}${modifiedSuffix} | ${getBoardHexTiles().length} HexTiles, ${getBoardPaths().length} paths (${width}×${height}px)${bestFitSuffix}`;
}

/**
 * Recomputes `state.isModified` against `state.baselineSnapshot`, toggles the
 * `#modified-badge` indicator, and refreshes `#status-text`.
 *
 * @returns {BoardDiffSummary}
 */
export function updateModifiedIndicator() {
  const diff = computeBoardDiff(state.baselineSnapshot, state.boardData);
  state.isModified = diff.isModified;

  if (dom.modifiedBadge) {
    dom.modifiedBadge.hidden = !state.isModified;
  }
  if (dom.modifyActions) {
    dom.modifyActions.hidden = !state.isModified;
  }
  if (dom.resetBoardBtn) {
    dom.resetBoardBtn.disabled = !state.isModified;
  }
  if (dom.restoreTerrainBtn) {
    dom.restoreTerrainBtn.hidden = !diff.hasTerrainChanges;
    dom.restoreTerrainBtn.disabled = !diff.hasTerrainChanges;
  }
  if (dom.restoreTokensBtn) {
    dom.restoreTokensBtn.hidden = !diff.hasTokenChanges;
    dom.restoreTokensBtn.disabled = !diff.hasTokenChanges;
  }
  if (dom.restoreHarborsBtn) {
    dom.restoreHarborsBtn.hidden = !diff.hasHarborChanges;
    dom.restoreHarborsBtn.disabled = !diff.hasHarborChanges;
  }
  updatePoolMismatchUI();
  updateStatusText();
  return diff;
}

/**
 * Updates a single palette button's `.palette-count` badge and tooltip from its
 * {@link PoolItemDiff}.
 *
 * @param {HTMLButtonElement} btn
 * @param {string} label
 * @param {PoolItemDiff|undefined} diffItem
 */
function applyPaletteCountBadge(btn, label, diffItem) {
  const badge = btn.querySelector(".palette-count");
  if (!badge) return;

  if (!diffItem) {
    badge.textContent = "";
    badge.classList.remove("count-ok", "count-excess", "count-missing");
    btn.removeAttribute("title");
    return;
  }

  badge.textContent = `${diffItem.actual}/${diffItem.expected}`;
  badge.classList.toggle("count-ok", diffItem.delta === 0);
  badge.classList.toggle("count-excess", diffItem.delta > 0);
  badge.classList.toggle("count-missing", diffItem.delta < 0);

  const deltaText =
    diffItem.delta === 0
      ? "balanced"
      : diffItem.delta > 0
        ? `+${diffItem.delta} excess`
        : `${diffItem.delta} missing`;
  btn.title = `${label}: ${diffItem.actual}/${diffItem.expected} (${deltaText})`;
}

/**
 * Formats a compact mismatch chip label such as `HILLS +1 (4/3)` or `6 -1 (1/2)`.
 *
 * @param {PoolItemDiff} item
 * @returns {string}
 */
function formatPoolMismatchChip(item) {
  const signedDelta = item.delta > 0 ? `+${item.delta}` : `${item.delta}`;
  return `${item.key} ${signedDelta} (${item.actual}/${item.expected})`;
}

/**
 * Appends a labeled mismatch category group into `#pool-mismatch-list`.
 *
 * @param {HTMLElement} container
 * @param {string} title
 * @param {PoolItemDiff[]} items
 */
function appendPoolMismatchGroup(container, title, items) {
  if (!items.length) return;

  const group = document.createElement("div");
  group.className = "pool-mismatch-group";

  const heading = document.createElement("span");
  heading.className = "pool-mismatch-group-title";
  heading.textContent = title;
  group.appendChild(heading);

  const chips = document.createElement("div");
  chips.className = "pool-mismatch-chips";

  for (const item of items) {
    const chip = document.createElement("span");
    chip.className =
      item.delta > 0
        ? "pool-mismatch-chip pool-mismatch-chip--excess"
        : "pool-mismatch-chip pool-mismatch-chip--missing";
    chip.textContent = formatPoolMismatchChip(item);
    chips.appendChild(chip);
  }

  group.appendChild(chips);
  container.appendChild(group);
}

/**
 * Recomputes live terrain, number-token, and harbor pool counts against the
 * scenario's official box pools and updates palette button counts plus the
 * `#pool-status` mismatch summary.
 *
 * @returns {PoolDiffSummary}
 */
export function updatePoolMismatchUI() {
  const poolDiff = computePoolDiff(state.boardData);

  dom.terrainButtons.forEach((btn) => {
    const key = btn.dataset.terrain || "";
    applyPaletteCountBadge(
      btn,
      key,
      poolDiff.hasExpectedPools ? poolDiff.terrains.get(key) : undefined
    );
  });

  dom.tokenButtons.forEach((btn) => {
    const rawToken = btn.dataset.token || "";
    if (isClearTokenValue(rawToken)) return;
    applyPaletteCountBadge(
      btn,
      `Token ${rawToken}`,
      poolDiff.hasExpectedPools ? poolDiff.tokens.get(rawToken) : undefined
    );
  });

  dom.harborButtons.forEach((btn) => {
    const key = btn.dataset.harbor || "";
    if (key === "NONE" || key === "REMOVE") return;
    applyPaletteCountBadge(
      btn,
      `${key} Harbor`,
      poolDiff.hasExpectedPools ? poolDiff.harbors.get(key) : undefined
    );
  });

  if (!dom.poolStatus) return poolDiff;

  if (!poolDiff.hasExpectedPools || !poolDiff.hasMismatches) {
    dom.poolStatus.hidden = true;
    if (dom.poolMismatchCount) {
      dom.poolMismatchCount.hidden = true;
      dom.poolMismatchCount.textContent = "0";
    }
    if (dom.poolMismatchList) {
      dom.poolMismatchList.replaceChildren();
      dom.poolMismatchList.hidden = true;
    }
    return poolDiff;
  }

  dom.poolStatus.hidden = false;

  if (dom.poolStatusLabel) {
    dom.poolStatusLabel.textContent = "Pool Mismatches";
  }
  if (dom.poolMismatchCount) {
    dom.poolMismatchCount.hidden = false;
    dom.poolMismatchCount.textContent = String(poolDiff.totalMismatches);
  }
  if (dom.poolMismatchList) {
    dom.poolMismatchList.replaceChildren();
    dom.poolMismatchList.hidden = false;
    appendPoolMismatchGroup(
      dom.poolMismatchList,
      "Terrain",
      poolDiff.terrainMismatches
    );
    appendPoolMismatchGroup(
      dom.poolMismatchList,
      "Tokens",
      poolDiff.tokenMismatches
    );
    appendPoolMismatchGroup(
      dom.poolMismatchList,
      "Harbors",
      poolDiff.harborMismatches
    );
  }

  return poolDiff;
}

/**
 * Updates the active seed readout in the Generate New Board section.
 *
 * @param {string|number|null|undefined} seed
 */
export function updateActiveSeedDisplay(seed) {
  if (!dom.activeSeedValue) return;
  const text = seed != null && String(seed).trim() !== "" ? String(seed) : "—";
  dom.activeSeedValue.textContent = text;
  dom.activeSeedValue.title = text;
}

/**
 * Handles typing inside `#seed-input`, updating the clear button and clearing
 * stale validation errors.
 */
export function handleSeedInput() {
  updateSeedClearButton();
  setSeedError(null);
}

/**
 * Clears `#seed-input`, resets any validation error, and refocuses the field.
 */
export function handleSeedClearClick() {
  if (!dom.seedInput) return;
  dom.seedInput.value = "";
  updateSeedClearButton();
  setSeedError(null);
  dom.seedInput.focus();
}

/**
 * Copies the current active seed to the clipboard and shows brief visual feedback.
 *
 * @returns {Promise<void>}
 */
export async function handleCopySeedClick() {
  const seedText =
    dom.activeSeedValue?.textContent?.trim() || String(state.seed || "");
  if (!seedText || seedText === "—") return;

  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(seedText);
      if (dom.copySeedBtn) {
        dom.copySeedBtn.textContent = "Copied!";
        clearTimeout(copyResetTimer);
        copyResetTimer = setTimeout(() => {
          if (dom.copySeedBtn) {
            dom.copySeedBtn.textContent = "Copy";
          }
        }, 1500);
      }
      return;
    }

    if (dom.activeSeedValue && window.getSelection) {
      const range = document.createRange();
      range.selectNodeContents(dom.activeSeedValue);
      const selection = window.getSelection();
      selection?.removeAllRanges();
      selection?.addRange(range);
    }
  } catch (err) {
    console.error("Failed to copy seed:", err);
  }
}

// ============================================================================
// SELECTION INSPECTOR & PALETTE HELPERS
// ============================================================================

/**
 * Removes the `active` class from every terrain, token, and harbor palette button.
 */
export function clearAllPaletteButtons() {
  [
    ...dom.terrainButtons,
    ...dom.tokenButtons,
    ...dom.harborButtons,
  ].forEach((btn) => btn.classList.remove("active"));
}

/**
 * Returns true if the given token button dataset value represents clearing a token.
 *
 * @param {string|null|undefined} rawToken
 * @returns {boolean}
 */
export function isClearTokenValue(rawToken) {
  const normalized = (rawToken || "").trim().toLowerCase();
  return ["", "clear", "none", "null"].includes(normalized);
}

/**
 * Returns true if the given path currently has an attached harbor.
 *
 * @param {Path|null|undefined} path
 * @returns {boolean}
 */
function pathHasAttachedHarbor(path) {
  if (!path) return false;
  if (path.harbor) return true;
  return getBoardHarbors().some((h) => h.edgeId === path.id);
}

/**
 * Determines which "Modify Board" subsections should be shown and expanded for
 * the given canvas selection.
 *
 * @param {BoardSelection} [selection]
 * @returns {ModifyBoardVisibility}
 */
export function getModifyBoardVisibility({
  hexTile = null,
  path = null,
  intersection = null,
  harbor = null,
} = {}) {
  if (harbor) {
    return {
      openBoard: true,
      showTerrain: false,
      showToken: false,
      showHarbor: true,
      harborTitle: "Modify Harbor",
      canRemoveHarbor: true,
      hint: null,
    };
  }

  if (intersection) {
    return {
      openBoard: false,
      showTerrain: false,
      showToken: false,
      showHarbor: false,
      harborTitle: "Modify Harbor",
      canRemoveHarbor: false,
      hint: "Intersections are view-only. Select a Hex Tile, Harbor, or Coastal Path to edit.",
    };
  }

  if (path) {
    if (path.type === "COASTAL") {
      const hasHarbor = pathHasAttachedHarbor(path);
      return {
        openBoard: true,
        showTerrain: false,
        showToken: false,
        showHarbor: true,
        harborTitle: hasHarbor ? "Modify Harbor" : "Add Harbor",
        canRemoveHarbor: hasHarbor,
        hint: null,
      };
    }
    return {
      openBoard: false,
      showTerrain: false,
      showToken: false,
      showHarbor: false,
      harborTitle: "Modify Harbor",
      canRemoveHarbor: false,
      hint: "Inland paths are view-only. Select a Hex Tile, Harbor, or Coastal Path to edit.",
    };
  }

  if (hexTile) {
    const canHaveToken =
      hexTile.terrain !== "DESERT" && hexTile.terrain !== "SEA";
    return {
      openBoard: true,
      showTerrain: true,
      showToken: canHaveToken,
      showHarbor: false,
      harborTitle: "Modify Harbor",
      canRemoveHarbor: false,
      hint: null,
    };
  }

  return {
    openBoard: false,
    showTerrain: false,
    showToken: false,
    showHarbor: false,
    harborTitle: "Modify Harbor",
    canRemoveHarbor: false,
    hint: "Select a Hex Tile, Harbor, or Coastal Path to edit.",
  };
}

/**
 * Synchronizes the collapsible "Modify Board" `<details>` container and its
 * terrain/token/harbor subsections with the active board selection.
 *
 * @param {BoardSelection} [selection]
 */
export function syncModifyBoardVisibility(selection = {}) {
  const vis = getModifyBoardVisibility(selection);

  if (dom.modifyBoardSection && vis.openBoard) {
    dom.modifyBoardSection.open = true;
  }
  if (dom.modifyBoardHint) {
    dom.modifyBoardHint.textContent = vis.hint || "";
    dom.modifyBoardHint.hidden = !vis.hint;
  }
  if (dom.modifyTerrainSection) {
    dom.modifyTerrainSection.hidden = !vis.showTerrain;
    dom.modifyTerrainSection.open = vis.showTerrain;
  }
  if (dom.modifyTokenSection) {
    dom.modifyTokenSection.hidden = !vis.showToken;
    dom.modifyTokenSection.open = vis.showToken;
  }
  if (dom.modifyHarborSection) {
    dom.modifyHarborSection.hidden = !vis.showHarbor;
    dom.modifyHarborSection.open = vis.showHarbor;
  }
  if (dom.modifyHarborSummary) {
    dom.modifyHarborSummary.textContent = vis.harborTitle;
  }
  if (dom.removeHarborBtn) {
    dom.removeHarborBtn.disabled = !vis.canRemoveHarbor;
    dom.removeHarborBtn.setAttribute(
      "aria-disabled",
      String(!vis.canRemoveHarbor)
    );
  }
}

/**
 * Updates `#selected-tile-info`, synchronizes the collapsible "Modify Board"
 * subsections, and highlights active palette buttons for the selected entity.
 *
 * @param {BoardSelection} [selection]
 */
export function updateSelection({
  hexTile = null,
  path = null,
  intersection = null,
  harbor = null,
} = {}) {
  clearAllPaletteButtons();
  syncModifyBoardVisibility({ hexTile, path, intersection, harbor });

  if (harbor) {
    const harborPath = state.pathMap.get(harbor.edgeId) || null;

    const intersectionIds =
      Array.isArray(harbor.intersectionIds) && harbor.intersectionIds.length
        ? harbor.intersectionIds
        : harborPath
          ? [harborPath.startIntersectionId, harborPath.endIntersectionId].filter(
              (id) => id != null
            )
          : [];

    const touchingHexTiles = getTouchingHexTilesForIntersections(
      intersectionIds,
      harborPath?.adjacentHexTileIds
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
// SIDEBAR, PALETTE & CANVAS EVENT HANDLERS
// ============================================================================

/**
 * Opens or closes the mobile sidebar drawer and updates toggle button state.
 *
 * @param {boolean} isOpen
 */
export function setSidebarOpen(isOpen) {
  if (!dom.sidebar || !dom.menuToggle) return;
  dom.sidebar.classList.toggle("open", isOpen);
  dom.menuToggle.setAttribute("aria-expanded", String(isOpen));
  dom.menuToggle.textContent = isOpen ? "✕ Close" : "☰ Menu";
}

/**
 * Closes the mobile sidebar drawer when clicking outside the drawer and menu toggle.
 *
 * @param {MouseEvent} event
 */
export function handleDocumentClick(event) {
  if (!dom.sidebar?.classList.contains("open")) return;
  const target = event.target;
  if (
    target instanceof Element &&
    !dom.sidebar.contains(target) &&
    !dom.menuToggle?.contains(target)
  ) {
    setSidebarOpen(false);
  }
}

/**
 * Toggles the mobile sidebar drawer open or closed.
 */
export function handleMenuToggleClick() {
  if (!dom.sidebar || !dom.menuToggle) return;
  const isOpen = dom.sidebar.classList.toggle("open");
  dom.menuToggle.setAttribute("aria-expanded", String(isOpen));
  dom.menuToggle.textContent = isOpen ? "✕ Close" : "☰ Menu";
}

/**
 * Closes the mobile sidebar drawer on Escape key press and restores focus.
 *
 * @param {KeyboardEvent} event
 */
export function handleDocumentKeydown(event) {
  if (event.key === "Escape" && dom.sidebar?.classList.contains("open")) {
    setSidebarOpen(false);
    dom.menuToggle?.focus();
  }
}

/**
 * Refreshes `#selected-tile-info`, palette visibility, and active palette
 * buttons for whichever entity is currently selected in `state`.
 */
function refreshCurrentSelection() {
  const activeHexTile = getSelectedHexTile();
  const activeIntersection = getSelectedIntersection();
  const activePath =
    state.selectedPathId !== null
      ? state.pathMap.get(state.selectedPathId) || null
      : null;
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
}

/**
 * Re-binds an active harbor selection after harbors are rebuilt from the
 * baseline snapshot: selects the restored harbor on the same coastal edge, or
 * falls back to selecting the coastal path if the harbor was removed.
 *
 * @param {number|null} prevSelectedHarborEdgeId
 */
function restoreHarborSelectionByEdge(prevSelectedHarborEdgeId) {
  if (prevSelectedHarborEdgeId === null) return;
  const restoredPath = state.pathMap.get(prevSelectedHarborEdgeId) || null;
  clearSelection();
  if (restoredPath?.harbor) {
    state.selectedHarborId = restoredPath.harbor.id;
  } else if (restoredPath) {
    state.selectedPathId = restoredPath.id;
  }
}

/**
 * Reverts all manual terrain, token, and harbor edits back to the original
 * unmodified baseline snapshot while preserving current layout and orientation.
 */
export function handleResetBoardClick() {
  if (!state.boardData || !state.baselineSnapshot || !state.isModified) return;

  const prevSelectedHarborEdgeId = getSelectedHarbor()?.edgeId ?? null;
  restoreBoardFromSnapshot(state.boardData, state.baselineSnapshot);
  rebuildLookupMaps();
  restoreHarborSelectionByEdge(prevSelectedHarborEdgeId);

  refreshCurrentSelection();
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Reverts only manual hex terrain edits back to the original unmodified
 * baseline snapshot while keeping harbor and token edits intact.
 */
export function handleRestoreTerrainClick() {
  if (!state.boardData || !state.baselineSnapshot) return;
  const diff = computeBoardDiff(state.baselineSnapshot, state.boardData);
  if (!diff.hasTerrainChanges) return;

  restoreTerrainsFromSnapshot(state.boardData, state.baselineSnapshot);
  refreshCurrentSelection();
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Reverts only manual number token edits back to the original unmodified
 * baseline snapshot while keeping terrain and harbor edits intact. Non-token
 * terrains (`DESERT`, `SEA`) always remain tokenless.
 */
export function handleRestoreTokensClick() {
  if (!state.boardData || !state.baselineSnapshot) return;
  const diff = computeBoardDiff(state.baselineSnapshot, state.boardData);
  if (!diff.hasTokenChanges) return;

  restoreTokensFromSnapshot(state.boardData, state.baselineSnapshot);
  refreshCurrentSelection();
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Reverts only manual harbor edits (additions, removals, moves, and type
 * changes) back to the original unmodified baseline snapshot while keeping hex
 * terrain and number token edits intact.
 */
export function handleRestoreHarborsClick() {
  if (!state.boardData || !state.baselineSnapshot) return;
  const diff = computeBoardDiff(state.baselineSnapshot, state.boardData);
  if (!diff.hasHarborChanges) return;

  const prevSelectedHarborEdgeId = getSelectedHarbor()?.edgeId ?? null;
  restoreHarborsFromSnapshot(state.boardData, state.baselineSnapshot);
  rebuildLookupMaps();
  restoreHarborSelectionByEdge(prevSelectedHarborEdgeId);

  refreshCurrentSelection();
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Marks a single button as active within a button collection.
 *
 * @param {NodeListOf<HTMLButtonElement>} buttons
 * @param {HTMLButtonElement} activeBtn
 */
export function setActiveButton(buttons, activeBtn) {
  buttons.forEach((btn) => btn.classList.toggle("active", btn === activeBtn));
}

/**
 * Applies the clicked terrain brush to the currently selected hex tile.
 *
 * @param {MouseEvent} event
 */
export function handleTerrainButtonClick(event) {
  const btn = /** @type {HTMLButtonElement} */ (event.currentTarget);
  setActiveButton(dom.terrainButtons, btn);
  state.brushTerrain = btn.dataset.terrain;

  const selectedHexTile = getSelectedHexTile();
  if (!selectedHexTile) return;

  selectedHexTile.terrain = state.brushTerrain;
  if (selectedHexTile.terrain === "DESERT" || selectedHexTile.terrain === "SEA") {
    selectedHexTile.numberToken = null;
  }

  updateSelection({ hexTile: selectedHexTile });
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Applies the clicked number token brush to the currently selected hex tile.
 *
 * @param {MouseEvent} event
 */
export function handleTokenButtonClick(event) {
  const btn = /** @type {HTMLButtonElement} */ (event.currentTarget);
  setActiveButton(dom.tokenButtons, btn);
  state.brushToken = btn.dataset.token;

  const selectedHexTile = getSelectedHexTile();
  if (!selectedHexTile) return;

  selectedHexTile.numberToken = isClearTokenValue(state.brushToken)
    ? null
    : Number(state.brushToken);

  updateSelection({ hexTile: selectedHexTile });
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Updates, attaches, or removes a harbor for the currently selected harbor or coastal path.
 *
 * @param {MouseEvent} event
 */
export function handleHarborButtonClick(event) {
  const btn = /** @type {HTMLButtonElement} */ (event.currentTarget);
  if (btn.disabled) return;

  setActiveButton(dom.harborButtons, btn);
  state.brushHarbor = btn.dataset.harbor;

  // Case 1: Editing an already-selected harbor
  const harbor = getSelectedHarbor();
  if (harbor) {
    if (state.brushHarbor === "NONE" || state.brushHarbor === "REMOVE") {
      const coastalPath = state.pathMap.get(harbor.edgeId) || null;
      removeHarbor(harbor.id);
      clearSelection();
      if (coastalPath) {
        state.selectedPathId = coastalPath.id;
        updateSelection({ path: coastalPath });
      } else {
        updateSelection({});
      }
    } else {
      harbor.type = state.brushHarbor;
      updateSelection({ harbor });
    }
    updateModifiedIndicator();
    renderCanvas(dom.canvas, dom.ctx);
    return;
  }

  // Case 2: Attaching, updating, or removing a harbor on a selected COASTAL path
  const path = getSelectedPath();
  if (!path || path.type !== "COASTAL" || !state.brushHarbor) {
    return;
  }

  if (state.brushHarbor === "NONE" || state.brushHarbor === "REMOVE") {
    const attachedHarbor =
      path.harbor || getBoardHarbors().find((h) => h.edgeId === path.id) || null;
    if (attachedHarbor) {
      removeHarbor(attachedHarbor.id);
      clearSelection();
      state.selectedPathId = path.id;
      const updatedPath = state.pathMap.get(path.id) || null;
      updateSelection({ path: updatedPath });
      updateModifiedIndicator();
      renderCanvas(dom.canvas, dom.ctx);
    }
    return;
  }

  if (path.harbor) {
    path.harbor.type = state.brushHarbor;
    clearSelection();
    state.selectedHarborId = path.harbor.id;
  } else {
    const harbors = getBoardHarbors();
    const nextId =
      harbors.reduce((max, h) => Math.max(max, Number(h.id) || 0), 0) + 1;
    /** @type {Harbor} */
    const newHarbor = {
      id: nextId,
      edgeId: path.id,
      type: state.brushHarbor,
      intersectionIds: [path.startIntersectionId, path.endIntersectionId],
    };
    harbors.push(newHarbor);
    state.harborMap.set(newHarbor.id, newHarbor);
    path.harbor = newHarbor;
    clearSelection();
    state.selectedHarborId = newHarbor.id;
  }

  updateSelection({ harbor: path.harbor });
  updateModifiedIndicator();
  renderCanvas(dom.canvas, dom.ctx);
}

/**
 * Hit-tests the canvas in foreground-to-background order
 * (Harbor → Intersection → Path → HexTile) and toggles selection.
 *
 * @param {MouseEvent} event
 */
export function handleCanvasClick(event) {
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
    renderCanvas(dom.canvas, dom.ctx);
    return;
  }

  // 2. Check deduplicated intersections (vertices) second
  const hitIntersection = findClickedIntersection(clickX, clickY);
  if (hitIntersection) {
    const toggleOff = state.selectedIntersectionId === hitIntersection.id;
    clearSelection();
    state.selectedIntersectionId = toggleOff ? null : hitIntersection.id;
    updateSelection({ intersection: toggleOff ? null : hitIntersection });
    renderCanvas(dom.canvas, dom.ctx);
    return;
  }

  // 3. Check deduplicated paths (edges) third
  const hitPath = findClickedPath(clickX, clickY);
  if (hitPath) {
    const toggleOff = state.selectedPathId === hitPath.id;
    clearSelection();
    state.selectedPathId = toggleOff ? null : hitPath.id;
    const selectedPath = toggleOff
      ? null
      : state.pathMap.get(hitPath.id) || null;
    updateSelection({ path: selectedPath });
    renderCanvas(dom.canvas, dom.ctx);
    return;
  }

  // 4. Check HexTiles last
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

  renderCanvas(dom.canvas, dom.ctx);
}
