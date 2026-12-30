package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.caliyeti.catanboardanalyzer.model.ScenarioPool.HarborType;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScenarioPoolTest {

  @Test
  void shuffleIsDeterministicForSameSeedAndSkipsTokensOnDesert() {
    List<Integer> tileIds = List.of(1, 2, 3, 4);
    List<String> terrainPool = List.of("FOREST", "HILLS", "DESERT", "MOUNTAINS");
    List<Integer> tokenPool = List.of(6, 8, 9);
    List<Integer> harborSlots = List.of(10, 20, 30);
    List<HarborType> harborPool = List.of(HarborType.GENERIC, HarborType.WOOD);

    ScenarioPool first =
        ScenarioPool.shuffle("test", 12345L, tileIds, terrainPool, tokenPool, harborSlots, harborPool);
    ScenarioPool second =
        ScenarioPool.shuffle("test", 12345L, tileIds, terrainPool, tokenPool, harborSlots, harborPool);

    assertEquals(first, second);
    assertEquals(4, first.tileTerrains().size());
    assertEquals(3, first.tileNumberTokens().size());
    assertEquals(2, first.pathHarbors().size());

    // Exactly the DESERT tile has no number token
    int desertTileId =
        first.tileTerrains().entrySet().stream()
            .filter(e -> "DESERT".equals(e.getValue()))
            .map(java.util.Map.Entry::getKey)
            .findFirst()
            .orElseThrow();
    assertFalse(first.tileNumberTokens().containsKey(desertTileId));

    // All assigned harbor paths come from the allowed slots
    assertTrue(harborSlots.containsAll(first.pathHarbors().keySet()));

    // Returned maps are immutable
    assertThrows(
        UnsupportedOperationException.class, () -> first.tileTerrains().put(99, "FOREST"));
  }

  @Test
  void shuffleProducesDifferentOrdersAcrossDifferentSeeds() {
    List<Integer> tileIds = List.of(1, 2, 3, 4, 5, 6);
    List<String> terrainPool =
        List.of("FOREST", "PASTURE", "FIELDS", "HILLS", "MOUNTAINS", "DESERT");
    List<Integer> tokenPool = List.of(4, 5, 6, 8, 9);
    List<Integer> harborSlots = List.of(10, 11, 12, 13, 14, 15);
    List<HarborType> harborPool = List.of(HarborType.GENERIC, HarborType.WOOD, HarborType.ORE);

    ScenarioPool a =
        ScenarioPool.shuffle("test", 1L, tileIds, terrainPool, tokenPool, harborSlots, harborPool);
    ScenarioPool b =
        ScenarioPool.shuffle("test", 999999L, tileIds, terrainPool, tokenPool, harborSlots, harborPool);

    assertNotEquals(a.tileTerrains(), b.tileTerrains());
  }
}
