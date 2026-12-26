package com.caliyeti.catanboardanalyzer.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public record ScenarioPool(
    String scenarioId,
    long seed,
    Map<Integer, String> tileTerrains,       // tileId -> FOREST, PASTURE, FIELDS, HILLS, MOUNTAINS, DESERT
    Map<Integer, Integer> tileNumberTokens,  // tileId -> 2..12 (null / absent for DESERT)
    Map<Integer, HarborType> pathHarbors     // coastal pathId -> HarborType
) {
    public ScenarioPool {
        tileTerrains = Map.copyOf(tileTerrains);
        tileNumberTokens = Map.copyOf(tileNumberTokens);
        pathHarbors = Map.copyOf(pathHarbors);
    }

    public enum HarborType {
        GENERIC, WOOD, SHEEP, WHEAT, BRICK, ORE
    }

    /**
     * Shuffles terrains, number tokens, and harbors across the fixed topology IDs.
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
        List<HarborType> harbors = new ArrayList<>(harborPool);
        List<Integer> availableHarborSlots = new ArrayList<>(harborSlotPathIds);

        Collections.shuffle(terrains, random);
        Collections.shuffle(tokens, random);
        Collections.shuffle(harbors, random);
        Collections.shuffle(availableHarborSlots, random);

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

        Map<Integer, HarborType> assignedHarbors = new LinkedHashMap<>();
        for (int i = 0; i < availableHarborSlots.size() && i < harbors.size(); i++) {
            assignedHarbors.put(availableHarborSlots.get(i), harbors.get(i));
        }

        return new ScenarioPool(
                scenarioId,
                seed,
                assignedTerrains,
                assignedTokens,
                assignedHarbors
        );
    }
}
