package com.caliyeti.catanboardanalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.caliyeti.catanboardanalyzer.model.PathType;
import com.caliyeti.catanboardanalyzer.model.Scenario;
import com.caliyeti.catanboardanalyzer.model.ScenarioPools;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.HexTileTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.IntersectionTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.PathTopology;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ScenarioRegistryTest {

  private final ScenarioRegistry registry = new ScenarioRegistry();

  @Test
  void catan34HasOfficialCountsAndPools() {
    ScenarioTopology topology = registry.getTopology(Scenario.CATAN_3_4);
    assertEquals("catan-3-4", topology.scenarioId());
    assertEquals(19, topology.hexTiles().size());
    assertEquals(54, topology.intersections().size());
    assertEquals(72, topology.paths().size());

    long coastalCount =
        topology.paths().stream().filter(p -> p.type() == PathType.COASTAL).count();
    long inlandCount =
        topology.paths().stream().filter(p -> p.type() == PathType.INLAND).count();
    assertEquals(30, coastalCount);
    assertEquals(42, inlandCount);

    assertEquals(19, registry.getTerrainPool(Scenario.CATAN_3_4).size());
    assertEquals(18, registry.getNumberTokenPool(Scenario.CATAN_3_4).size());
    assertEquals(9, registry.getHarborPool(Scenario.CATAN_3_4).size());
    assertEquals(30, registry.getHarborSlotPathIds(Scenario.CATAN_3_4).size());
    assertEquals(9, registry.getRecommendedHarborSlotPathIds(Scenario.CATAN_3_4).size());

    ScenarioPools expectedPools = registry.getExpectedPools(Scenario.CATAN_3_4);
    assertNotNull(expectedPools);
    assertEquals(
        19, expectedPools.terrains().values().stream().mapToInt(Integer::intValue).sum());
    assertEquals(
        18, expectedPools.numberTokens().values().stream().mapToInt(Integer::intValue).sum());
    assertEquals(9, expectedPools.harbors().values().stream().mapToInt(Integer::intValue).sum());
    assertEquals(4, expectedPools.terrains().get("FOREST"));
    assertEquals(1, expectedPools.terrains().get("DESERT"));
    assertEquals(2, expectedPools.numberTokens().get(6));
    assertEquals(4, expectedPools.harbors().get("GENERIC"));
    assertEquals(1, expectedPools.harbors().get("SHEEP"));
  }

  @Test
  void catan56HasOfficialCountsAndPools() {
    ScenarioTopology topology = registry.getTopology(Scenario.CATAN_5_6);
    assertEquals("catan-5-6", topology.scenarioId());
    assertEquals(30, topology.hexTiles().size());
    assertEquals(80, topology.intersections().size());
    assertEquals(109, topology.paths().size());

    long coastalCount =
        topology.paths().stream().filter(p -> p.type() == PathType.COASTAL).count();
    long inlandCount =
        topology.paths().stream().filter(p -> p.type() == PathType.INLAND).count();
    assertEquals(38, coastalCount);
    assertEquals(71, inlandCount);

    assertEquals(30, registry.getTerrainPool(Scenario.CATAN_5_6).size());
    assertEquals(28, registry.getNumberTokenPool(Scenario.CATAN_5_6).size());
    assertEquals(11, registry.getHarborPool(Scenario.CATAN_5_6).size());
    assertEquals(38, registry.getHarborSlotPathIds(Scenario.CATAN_5_6).size());
    assertEquals(11, registry.getRecommendedHarborSlotPathIds(Scenario.CATAN_5_6).size());

    ScenarioPools expectedPools = registry.getExpectedPools(Scenario.CATAN_5_6);
    assertNotNull(expectedPools);
    assertEquals(
        30, expectedPools.terrains().values().stream().mapToInt(Integer::intValue).sum());
    assertEquals(
        28, expectedPools.numberTokens().values().stream().mapToInt(Integer::intValue).sum());
    assertEquals(11, expectedPools.harbors().values().stream().mapToInt(Integer::intValue).sum());
    assertEquals(6, expectedPools.terrains().get("FOREST"));
    assertEquals(2, expectedPools.terrains().get("DESERT"));
    assertEquals(3, expectedPools.numberTokens().get(6));
    assertEquals(5, expectedPools.harbors().get("GENERIC"));
    assertEquals(2, expectedPools.harbors().get("SHEEP"));
  }

  @ParameterizedTest
  @EnumSource(Scenario.class)
  void topologyAdjacenciesAndHarborSlotsAreConsistent(Scenario scenario) {
    ScenarioTopology topology = registry.getTopology(scenario);
    assertNotNull(topology);
    assertEquals(topology.hexTiles().size(), registry.getAxialCoords(scenario).size());

    Map<Integer, IntersectionTopology> intersectionById =
        topology.intersections().stream()
            .collect(Collectors.toMap(IntersectionTopology::id, Function.identity()));
    Map<Integer, PathTopology> pathById =
        topology.paths().stream()
            .collect(Collectors.toMap(PathTopology::id, Function.identity()));

    // Every hex tile has 6 distinct valid intersections that point back to the tile
    for (HexTileTopology tile : topology.hexTiles()) {
      assertEquals(6, tile.intersectionIds().size());
      assertEquals(6, new HashSet<>(tile.intersectionIds()).size());
      for (int intersectionId : tile.intersectionIds()) {
        IntersectionTopology intersection = intersectionById.get(intersectionId);
        assertNotNull(intersection);
        assertTrue(intersection.adjacentHexTileIds().contains(tile.id()));
      }
    }

    // Every path connects 2 distinct intersections and matches COASTAL (1 tile) vs INLAND (2 tiles)
    for (PathTopology path : topology.paths()) {
      assertNotEquals(path.startIntersectionId(), path.endIntersectionId());
      IntersectionTopology start = intersectionById.get(path.startIntersectionId());
      IntersectionTopology end = intersectionById.get(path.endIntersectionId());
      assertNotNull(start);
      assertNotNull(end);
      assertTrue(start.adjacentPathIds().contains(path.id()));
      assertTrue(end.adjacentPathIds().contains(path.id()));

      if (path.type() == PathType.COASTAL) {
        assertEquals(1, path.adjacentHexTileIds().size());
      } else {
        assertEquals(PathType.INLAND, path.type());
        assertEquals(2, path.adjacentHexTileIds().size());
      }
    }

    // Every harbor slot references a valid COASTAL path
    Set<Integer> coastalPathIds =
        topology.paths().stream()
            .filter(p -> p.type() == PathType.COASTAL)
            .map(PathTopology::id)
            .collect(Collectors.toSet());
    for (int slotPathId : registry.getHarborSlotPathIds(scenario)) {
      assertTrue(coastalPathIds.contains(slotPathId));
      assertEquals(PathType.COASTAL, pathById.get(slotPathId).type());
    }

    // Recommended harbor slots are distinct COASTAL paths with zero shared intersections and
    // at least 2 coastal edges of separation between consecutive harbors
    var recommendedSlots = registry.getRecommendedHarborSlotPathIds(scenario);
    assertEquals(registry.getHarborPool(scenario).size(), recommendedSlots.size());
    assertEquals(recommendedSlots.size(), new HashSet<>(recommendedSlots).size());

    Set<Integer> recommendedEndpoints = new HashSet<>();
    for (int slotPathId : recommendedSlots) {
      assertTrue(coastalPathIds.contains(slotPathId));
      PathTopology slotPath = pathById.get(slotPathId);
      assertEquals(PathType.COASTAL, slotPath.type());
      assertTrue(
          recommendedEndpoints.add(slotPath.startIntersectionId()),
          "Recommended harbor slots must not share start intersection "
              + slotPath.startIntersectionId());
      assertTrue(
          recommendedEndpoints.add(slotPath.endIntersectionId()),
          "Recommended harbor slots must not share end intersection "
              + slotPath.endIntersectionId());
    }

    Set<Integer> recommendedSlotSet = new HashSet<>(recommendedSlots);
    for (PathTopology path : topology.paths()) {
      if (path.type() == PathType.COASTAL && !recommendedSlotSet.contains(path.id())) {
        boolean connectsTwoHarbors =
            recommendedEndpoints.contains(path.startIntersectionId())
                && recommendedEndpoints.contains(path.endIntersectionId());
        assertTrue(
            !connectsTwoHarbors,
            "Coastal path #"
                + path.id()
                + " directly links two recommended harbors with only 1 edge separation");
      }
    }
  }
}
