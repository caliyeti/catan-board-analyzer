package com.caliyeti.catanboardanalyzer.model;

import com.caliyeti.catanboardanalyzer.model.ScenarioPool.HarborType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable expected game-piece pool counts for a Catan scenario, broken down by terrain type,
 * dice-roll number token, and harbor type.
 *
 * <p>Map iteration order is preserved deterministically so serialized JSON responses remain stable
 * across requests.
 *
 * @param terrains immutable map of terrain name (for example {@code "FOREST"}, {@code "DESERT"}) to
 *     expected hex tile count
 * @param numberTokens immutable map of dice-roll number token ({@code 2}–{@code 12}) to expected
 *     number disc count
 * @param harbors immutable map of harbor type name (for example {@code "GENERIC"}, {@code "WOOD"})
 *     to expected harbor count
 */
public record ScenarioPools(
    Map<String, Integer> terrains,
    Map<Integer, Integer> numberTokens,
    Map<String, Integer> harbors) {

  private static final ScenarioPools EMPTY = new ScenarioPools(Map.of(), Map.of(), Map.of());

  /**
   * Defensively copies each count map into an unmodifiable order-preserving map, replacing
   * {@code null} with an empty map.
   */
  public ScenarioPools {
    terrains =
        terrains == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(terrains));
    numberTokens =
        numberTokens == null
            ? Map.of()
            : Collections.unmodifiableMap(new LinkedHashMap<>(numberTokens));
    harbors =
        harbors == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(harbors));
  }

  /**
   * Returns an empty {@code ScenarioPools} instance with no expected items.
   *
   * @return empty immutable {@link ScenarioPools}
   */
  public static ScenarioPools empty() {
    return EMPTY;
  }

  /**
   * Builds a {@link ScenarioPools} summary by tallying item frequencies from the raw scenario pool
   * multisets.
   *
   * @param terrainPool multiset of terrain names in the scenario box
   * @param numberTokenPool multiset of dice-roll number tokens ({@code 2}–{@code 12})
   * @param harborPool multiset of {@link HarborType} values in the scenario box
   * @return immutable {@link ScenarioPools} with deterministic key ordering
   */
  public static ScenarioPools fromLists(
      List<String> terrainPool, List<Integer> numberTokenPool, List<HarborType> harborPool) {
    Map<String, Integer> terrainCounts = new LinkedHashMap<>();
    if (terrainPool != null) {
      for (String terrain : terrainPool) {
        terrainCounts.merge(terrain, 1, Integer::sum);
      }
    }

    Map<Integer, Integer> tokenCounts = new TreeMap<>();
    if (numberTokenPool != null) {
      for (Integer token : numberTokenPool) {
        tokenCounts.merge(token, 1, Integer::sum);
      }
    }

    Map<String, Integer> harborCounts = new LinkedHashMap<>();
    if (harborPool != null) {
      for (HarborType harbor : harborPool) {
        harborCounts.merge(harbor.name(), 1, Integer::sum);
      }
    }

    return new ScenarioPools(terrainCounts, tokenCounts, harborCounts);
  }
}
