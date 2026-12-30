import { state } from "./board-state.js";
import {
  dom,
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
 * Commits the selected scenario, generates a fresh board seed, and triggers an
 * immediate board fetch.
 */
export function handleShuffleClick() {
  state.activeScenario = dom.scenarioSelect?.value || state.activeScenario;
  state.seed = Date.now();
  scheduleFetch(0);
}

/**
 * Wires DOM event listeners and initializes responsive canvas observation.
 */
export function initApp() {
  state.activeScenario = dom.scenarioSelect?.value || "catan-3-4";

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
  dom.shuffleBtn?.addEventListener("click", handleShuffleClick);
  document.addEventListener("click", handleDocumentClick);
  document.addEventListener("keydown", handleDocumentKeydown);

  if (dom.container) {
    const resizeObserver = new ResizeObserver(() => scheduleFetch(10));
    resizeObserver.observe(dom.container);
  }
}

initApp();
