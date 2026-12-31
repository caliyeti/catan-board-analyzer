package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SeedResolverTest {

  @Test
  void resolveParsesNumericLongSeedsExactlyForBackwardCompatibility() {
    SeedResolver.ResolvedSeed positive = SeedResolver.resolve("  42  ");
    assertEquals("42", positive.displaySeed());
    assertEquals(42L, positive.numericSeed());

    SeedResolver.ResolvedSeed negative = SeedResolver.resolve("-42");
    assertEquals("-42", negative.displaySeed());
    assertEquals(-42L, negative.numericSeed());

    SeedResolver.ResolvedSeed maxLong = SeedResolver.resolve(String.valueOf(Long.MAX_VALUE));
    assertEquals(String.valueOf(Long.MAX_VALUE), maxLong.displaySeed());
    assertEquals(Long.MAX_VALUE, maxLong.numericSeed());

    SeedResolver.ResolvedSeed minLong = SeedResolver.resolve(String.valueOf(Long.MIN_VALUE));
    assertEquals(String.valueOf(Long.MIN_VALUE), minLong.displaySeed());
    assertEquals(Long.MIN_VALUE, minLong.numericSeed());
  }

  @Test
  void resolveDeterministicallyHashesNamedTextSeeds() {
    SeedResolver.ResolvedSeed first = SeedResolver.resolve("  friday-night  ");
    SeedResolver.ResolvedSeed second = SeedResolver.resolve("friday-night");
    SeedResolver.ResolvedSeed different = SeedResolver.resolve("saturday-night");

    assertEquals("friday-night", first.displaySeed());
    assertEquals(first, second);
    assertNotEquals(first.numericSeed(), different.numericSeed());

    // Overflowing numeric strings are hashed deterministically as text rather than failing
    SeedResolver.ResolvedSeed huge = SeedResolver.resolve("99999999999999999999999");
    assertEquals("99999999999999999999999", huge.displaySeed());
    assertEquals(huge, SeedResolver.resolve("99999999999999999999999"));
  }

  @Test
  void resolveGeneratesRandomSeedWhenNullOrBlankAndEnforcesMaxLength() {
    SeedResolver.ResolvedSeed fromNull = SeedResolver.resolve(null);
    SeedResolver.ResolvedSeed fromBlank = SeedResolver.resolve("   ");

    assertFalse(fromNull.displaySeed().isBlank());
    assertEquals(fromNull.numericSeed(), Long.parseLong(fromNull.displaySeed()));
    assertFalse(fromBlank.displaySeed().isBlank());
    assertEquals(fromBlank.numericSeed(), Long.parseLong(fromBlank.displaySeed()));

    String exactMax = "a".repeat(SeedResolver.MAX_SEED_LENGTH);
    assertEquals(exactMax, SeedResolver.resolve(exactMax).displaySeed());

    String tooLong = "a".repeat(SeedResolver.MAX_SEED_LENGTH + 1);
    assertThrows(IllegalArgumentException.class, () -> SeedResolver.resolve(tooLong));
  }
}
