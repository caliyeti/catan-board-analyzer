package com.caliyeti.catanboardanalyzer.model;

/**
 * Toggleable board-generation constraints applied during board creation and targeted shuffles.
 */
public enum BoardGenerationRestriction {
  /**
   * Restricts coastal harbors to the scenario's official evenly spaced perimeter slots instead of
   * arbitrary coastal edges.
   */
  RECOMMENDED_HARBOR_PLACEMENT
}
