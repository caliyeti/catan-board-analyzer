package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TerrainTest {

  @ParameterizedTest
  @EnumSource(
      value = Terrain.class,
      names = {"SEA", "LAKE", "FOG", "ICEBERG"})
  void nonLandTerrainsReportFalseForIsLandAndAcceptsNumberToken(Terrain terrain) {
    assertFalse(terrain.isLand());
    assertFalse(terrain.acceptsNumberToken());
  }

  @Test
  void desertIsLandButDoesNotAcceptNumberToken() {
    assertTrue(Terrain.DESERT.isLand());
    assertFalse(Terrain.DESERT.acceptsNumberToken());
  }

  @ParameterizedTest
  @EnumSource(
      value = Terrain.class,
      names = {
        "FOREST",
        "PASTURE",
        "FIELDS",
        "HILLS",
        "MOUNTAINS",
        "GOLD",
        "RIVER",
        "SWAMP",
        "VOLCANO",
        "JUNGLE"
      })
  void producingLandTerrainsReportTrueForIsLandAndAcceptsNumberToken(Terrain terrain) {
    assertTrue(terrain.isLand());
    assertTrue(terrain.acceptsNumberToken());
  }
}
