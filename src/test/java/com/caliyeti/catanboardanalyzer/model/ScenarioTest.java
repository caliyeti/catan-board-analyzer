package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ScenarioTest {

  @Test
  void fromKeyDefaultsToCatan34WhenNull() {
    assertEquals(Scenario.CATAN_3_4, Scenario.fromKey(null));
  }

  @ParameterizedTest
  @CsvSource({
    "catan-3-4, CATAN_3_4",
    "CATAN-3-4, CATAN_3_4",
    "'  catan-3-4  ', CATAN_3_4",
    "catan-5-6, CATAN_5_6",
    "Catan-5-6, CATAN_5_6",
    "'  CATAN-5-6 ', CATAN_5_6"
  })
  void fromKeyResolvesCaseInsensitiveAndTrimmedKeys(String input, Scenario expected) {
    assertEquals(expected, Scenario.fromKey(input));
  }

  @Test
  void keyReturnsExpectedCanonicalStrings() {
    assertEquals("catan-3-4", Scenario.CATAN_3_4.key());
    assertEquals("catan-5-6", Scenario.CATAN_5_6.key());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "unknown", "seafarers-3-4", "catan_3_4"})
  void fromKeyThrowsOnUnsupportedScenario(String invalidKey) {
    assertThrows(IllegalArgumentException.class, () -> Scenario.fromKey(invalidKey));
  }
}
