package com.caliyeti.catanboardanalyzer.model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Resolves user-supplied numeric or arbitrary text seeds into a canonical display string and a
 * deterministic 64-bit {@code long} PRNG seed.
 *
 * <p>Inputs that parse directly as signed 64-bit Java {@code Long} values use that exact {@code
 * long} value for backward compatibility with numeric seeds. All other non-blank strings up to
 * {@link #MAX_SEED_LENGTH} characters are deterministically mapped to a 64-bit {@code long} via
 * the first 8 big-endian bytes of their UTF-8 SHA-256 digest.
 */
public final class SeedResolver {

  /** Maximum allowed character length for a trimmed seed string. */
  public static final int MAX_SEED_LENGTH = 128;

  private SeedResolver() {}

  /**
   * Canonical seed pair holding both the display/API string and the resolved 64-bit PRNG seed.
   *
   * @param displaySeed canonical trimmed seed string returned in API responses
   * @param numericSeed deterministic 64-bit seed passed to {@link java.util.Random}
   */
  public record ResolvedSeed(String displaySeed, long numericSeed) {}

  /**
   * Resolves an optional raw seed string into a {@link ResolvedSeed}.
   *
   * <p>When {@code rawSeed} is {@code null} or blank, a random 64-bit seed is generated.
   *
   * @param rawSeed optional user-supplied seed string (numeric or arbitrary text)
   * @return resolved canonical display string and deterministic 64-bit PRNG seed
   * @throws IllegalArgumentException if the trimmed seed exceeds {@link #MAX_SEED_LENGTH}
   *     characters
   */
  public static ResolvedSeed resolve(String rawSeed) {
    if (rawSeed == null || rawSeed.isBlank()) {
      long randomSeed = ThreadLocalRandom.current().nextLong();
      return new ResolvedSeed(Long.toString(randomSeed), randomSeed);
    }

    String normalized = rawSeed.trim();
    if (normalized.length() > MAX_SEED_LENGTH) {
      throw new IllegalArgumentException(
          "Seed must be at most " + MAX_SEED_LENGTH + " characters");
    }

    return new ResolvedSeed(normalized, toNumericSeed(normalized));
  }

  /**
   * Converts a validated non-blank seed string into its deterministic 64-bit {@code long} seed.
   *
   * @param normalizedSeed trimmed non-blank seed string
   * @return exact parsed {@code long} when numeric, or first 8 big-endian SHA-256 bytes otherwise
   */
  public static long toNumericSeed(String normalizedSeed) {
    try {
      return Long.parseLong(normalizedSeed);
    } catch (NumberFormatException ignored) {
      return sha256ToLong(normalizedSeed);
    }
  }

  private static long sha256ToLong(String value) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
      return ByteBuffer.wrap(hash, 0, Long.BYTES).getLong();
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 algorithm unavailable", e);
    }
  }
}
