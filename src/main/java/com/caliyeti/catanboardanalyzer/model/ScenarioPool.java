package com.caliyeti.catanboardanalyzer.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Seeded randomized allocation of terrains, dice-roll number tokens, and coastal harbors mapped to
 * static topology IDs for a scenario.
 *
 * @param scenarioId canonical scenario identifier key
 * @param seed random seed used to produce this allocation
 * @param tileTerrains immutable map from hex tile ID to assigned terrain name (such as
 *     {@code "FOREST"} or {@code "DESERT"})
 * @param tileNumberTokens immutable map from hex tile ID to dice-roll token ({@code 2}–{@code 12});
 *     non-producing tiles such as {@code "DESERT"} are omitted
 * @param pathHarbors immutable map from coastal path ID to assigned {@link HarborType}
 */
public record ScenarioPool(
    String scenarioId,
    long seed,
    Map<Integer, String> tileTerrains,
    Map<Integer, Integer> tileNumberTokens,
    Map<Integer, HarborType> pathHarbors
) {
    /**
     * Defensively copies assignment maps into immutable maps.
     */
    public ScenarioPool {
        tileTerrains = Map.copyOf(tileTerrains);
        tileNumberTokens = Map.copyOf(tileNumberTokens);
        pathHarbors = Map.copyOf(pathHarbors);
    }

    /**
     * Harbor trade types available in a scenario's harbor pool.
     */
    public enum HarborType {
        /** Generic 3:1 maritime trade harbor. */
        GENERIC,
        /** Specialized 2:1 lumber (wood) harbor. */
        WOOD,
        /** Specialized 2:1 wool (sheep) harbor. */
        SHEEP,
        /** Specialized 2:1 grain (wheat) harbor. */
        WHEAT,
        /** Specialized 2:1 brick harbor. */
        BRICK,
        /** Specialized 2:1 ore harbor. */
        ORE
    }

    /**
     * Deterministically shuffles terrains, number tokens, harbor types, and harbor slots across the
     * fixed topology IDs using {@link Random} seeded with {@code seed}.
     *
     * @param scenarioId canonical scenario identifier key
     * @param seed random seed for deterministic shuffling
     * @param tileIds ordered list of hex tile IDs to assign terrains and tokens to
     * @param terrainPool multiset of terrain names matching the scenario's tile count
     * @param numberTokenPool multiset of dice-roll numbers assigned to non-desert tiles
     * @param harborSlotPathIds candidate coastal path IDs eligible to receive harbors
     * @param harborPool multiset of {@link HarborType} values to place on coastal slots
     * @return immutable {@link ScenarioPool} holding the shuffled assignments
     */
    public static ScenarioPool shuffle(
            String scenarioId,
            long seed,
            List<Integer> tileIds,
            List<String> terrainPool,
            List<Integer> numberTokenPool,
            List<Integer> harborSlotPathIds,
            List<HarborType> harborPool
    ) {
        Random random = new Random(seed);

        List<String> terrains = new ArrayList<>(terrainPool);
        List<Integer> tokens = new ArrayList<>(numberTokenPool);

        Collections.shuffle(terrains, random);
        Collections.shuffle(tokens, random);

        Map<Integer, HarborType> assignedHarbors =
                shuffleHarbors(harborSlotPathIds, harborPool, random);

        Map<Integer, String> assignedTerrains = new LinkedHashMap<>();
        Map<Integer, Integer> assignedTokens = new LinkedHashMap<>();
        int tokenIdx = 0;

        for (int i = 0; i < tileIds.size(); i++) {
            int tileId = tileIds.get(i);
            String terrain = terrains.get(i);
            assignedTerrains.put(tileId, terrain);

            if (!"DESERT".equalsIgnoreCase(terrain) && tokenIdx < tokens.size()) {
                assignedTokens.put(tileId, tokens.get(tokenIdx++));
            }
        }

        return new ScenarioPool(
                scenarioId,
                seed,
                assignedTerrains,
                assignedTokens,
                assignedHarbors
        );
    }

    /**
     * Deterministically shuffles terrains and number tokens across {@code tileIds} using
     * {@link Random} seeded with {@code seed}, leaving harbor assignments empty so harbor
     * placement can be generated independently.
     *
     * @param scenarioId canonical scenario identifier key
     * @param seed random seed for deterministic terrain and token shuffling
     * @param tileIds ordered list of hex tile IDs to assign terrains and tokens to
     * @param terrainPool multiset of terrain names matching the scenario's tile count
     * @param numberTokenPool multiset of dice-roll numbers assigned to non-desert tiles
     * @return immutable {@link ScenarioPool} holding shuffled terrains and tokens with empty
     *     {@link #pathHarbors()}
     */
    public static ScenarioPool shuffleTiles(
            String scenarioId,
            long seed,
            List<Integer> tileIds,
            List<String> terrainPool,
            List<Integer> numberTokenPool
    ) {
        return shuffle(scenarioId, seed, tileIds, terrainPool, numberTokenPool, List.of(), List.of());
    }

    /**
     * Deterministically shuffles harbor types and candidate coastal slots using the provided
     * {@link Random} instance.
     *
     * @param harborSlotPathIds candidate coastal path IDs eligible to receive harbors
     * @param harborPool multiset of {@link HarborType} values to place on coastal slots
     * @param random deterministic random source controlling both type and slot order
     * @return immutable map from coastal path ID to assigned {@link HarborType}
     */
    public static Map<Integer, HarborType> shuffleHarbors(
            List<Integer> harborSlotPathIds,
            List<HarborType> harborPool,
            Random random
    ) {
        List<HarborType> harbors = new ArrayList<>(harborPool);
        List<Integer> availableHarborSlots = new ArrayList<>(harborSlotPathIds);

        Collections.shuffle(harbors, random);
        Collections.shuffle(availableHarborSlots, random);

        Map<Integer, HarborType> assignedHarbors = new LinkedHashMap<>();
        for (int i = 0; i < availableHarborSlots.size() && i < harbors.size(); i++) {
            assignedHarbors.put(availableHarborSlots.get(i), harbors.get(i));
        }
        return Map.copyOf(assignedHarbors);
    }
}
