import { state, clearBaselineSnapshot } from "./board-state.js";
import {
  dom,
  getSelectedBoardGenerationRestrictions,
  applyBoardGenerationRestrictionsToCheckboxes,
  parseSeedInput,
  generateRandomSeed,
  setSeedError,
  updateSeedClearButton,
  handleSeedInput,
  handleSeedClearClick,
  handleCopySeedClick,
  handleResetBoardClick,
  handleRestoreTerrainClick,
  handleRestoreTokensClick,
  handleRestoreHarborsClick,
  handleMenuToggleClick,
  handleTerrainButtonClick,
  handleTokenButtonClick,
  handleHarborButtonClick,
  handleCanvasClick,
  handleDocumentClick,
  handleDocumentKeydown,
} from "./ui.js";
import { scheduleFetch } from "./api.js";

// ============================================================================
// APPLICATION ENTRY POINT
// ============================================================================

/**
 * Applies optional `?scenario=`, `?seed=`, and `?boardGenerationRestrictions=`
 * URL query parameters on startup. When `?boardGenerationRestrictions` is
 * present (including empty `?boardGenerationRestrictions=`), checkbox states
 * are synchronized to the listed keys; when omitted, the HTML default checkbox
 * states are preserved.
 */
export function applyInitialUrlParams() {
  const params = new URLSearchParams(window.location.search);

  const urlScenario = params.get("scenario");
  if (urlScenario && dom.scenarioSelect) {
    const normalized = urlScenario.trim().toLowerCase();
    const matchedOption = Array.from(dom.scenarioSelect.options).find(
      (opt) => opt.value.toLowerCase() === normalized
    );
    if (matchedOption) {
      dom.scenarioSelect.value = matchedOption.value;
    }
  }
  state.activeScenario = dom.scenarioSelect?.value || "catan-3-4";

  if (params.has("boardGenerationRestrictions")) {
    const urlRestrictions = params
      .getAll("boardGenerationRestrictions")
      .flatMap((value) => value.split(","));
    applyBoardGenerationRestrictionsToCheckboxes(urlRestrictions);
  }
  state.activeBoardGenerationRestrictions =
    getSelectedBoardGenerationRestrictions();

  const urlSeed = params.get("seed");
  if (urlSeed !== null && urlSeed.trim() !== "") {
    const parsed = parseSeedInput(urlSeed);
    if (parsed.valid && parsed.seed !== null) {
      state.seed = parsed.seed;
      setSeedError(null);
      return;
    }
    setSeedError(`Invalid URL seed "${urlSeed}". Generated a random board instead.`);
  }

  state.seed = generateRandomSeed();
}

/**
 * Validates any entered seed, commits the selected scenario and board
 * generation restrictions, generates a fresh seed when blank, and triggers an
 * immediate board fetch.
 */
export function handleShuffleClick() {
  const parsed = parseSeedInput(dom.seedInput?.value ?? "");
  if (!parsed.valid) {
    setSeedError(parsed.error);
    dom.seedInput?.focus();
    return;
  }

  setSeedError(null);
  clearBaselineSnapshot();
  state.activeScenario = dom.scenarioSelect?.value || state.activeScenario;
  state.activeBoardGenerationRestrictions =
    getSelectedBoardGenerationRestrictions();
  state.seed =
    parsed.seed !== null ? parsed.seed : generateRandomSeed(state.seed);
  scheduleFetch(0);
}

/**
 * Submits board generation when pressing Enter inside `#seed-input`.
 *
 * @param {KeyboardEvent} event
 */
export function handleSeedKeydown(event) {
  if (event.key === "Enter") {
    event.preventDefault();
    handleShuffleClick();
  }
}

/**
 * Wires DOM event listeners and initializes responsive canvas observation.
 */
export function initApp() {
  applyInitialUrlParams();
  updateSeedClearButton();

  dom.menuToggle?.addEventListener("click", handleMenuToggleClick);
  dom.terrainButtons.forEach((btn) =>
    btn.addEventListener("click", handleTerrainButtonClick)
  );
  dom.tokenButtons.forEach((btn) =>
    btn.addEventListener("click", handleTokenButtonClick)
  );
  dom.harborButtons.forEach((btn) =>
    btn.addEventListener("click", handleHarborButtonClick)
  );
  dom.canvas?.addEventListener("click", handleCanvasClick);
  dom.orientationSelect?.addEventListener("change", () => scheduleFetch(0));
  dom.seedInput?.addEventListener("input", handleSeedInput);
  dom.seedInput?.addEventListener("keydown", handleSeedKeydown);
  dom.seedClearBtn?.addEventListener("click", handleSeedClearClick);
  dom.copySeedBtn?.addEventListener("click", handleCopySeedClick);
  dom.resetBoardBtn?.addEventListener("click", handleResetBoardClick);
  dom.restoreTerrainBtn?.addEventListener("click", handleRestoreTerrainClick);
  dom.restoreTokensBtn?.addEventListener("click", handleRestoreTokensClick);
  dom.restoreHarborsBtn?.addEventListener("click", handleRestoreHarborsClick);
  dom.shuffleBtn?.addEventListener("click", handleShuffleClick);
  document.addEventListener("click", handleDocumentClick);
  document.addEventListener("keydown", handleDocumentKeydown);

  if (dom.container) {
    const resizeObserver = new ResizeObserver(() => scheduleFetch(10));
    resizeObserver.observe(dom.container);
  }
}

initApp();
