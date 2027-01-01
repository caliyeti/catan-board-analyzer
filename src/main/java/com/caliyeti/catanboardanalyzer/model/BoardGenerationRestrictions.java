package com.caliyeti.catanboardanalyzer.model;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Immutable set of {@link BoardGenerationRestriction} constraints applied during board generation
 * and targeted shuffles.
 *
 * @param enabled immutable set of enabled {@link BoardGenerationRestriction} flags
 */
public record BoardGenerationRestrictions(Set<BoardGenerationRestriction> enabled) {

  /** Empty board generation restriction set (all constraints disabled). */
  public static final BoardGenerationRestrictions NONE =
      new BoardGenerationRestrictions(Set.of());

  /**
   * Defensively copies {@code enabled} into an immutable {@link EnumSet}-backed set, normalizing
   * {@code null} or empty inputs to {@link Set#of()}.
   */
  public BoardGenerationRestrictions {
    if (enabled == null || enabled.isEmpty()) {
      enabled = Set.of();
    } else {
      EnumSet<BoardGenerationRestriction> copy = EnumSet.noneOf(BoardGenerationRestriction.class);
      for (BoardGenerationRestriction restriction : enabled) {
        if (restriction != null) {
          copy.add(restriction);
        }
      }
      enabled = copy.isEmpty() ? Set.of() : Collections.unmodifiableSet(copy);
    }
  }

  /**
   * Creates a {@link BoardGenerationRestrictions} instance containing the supplied flags.
   *
   * @param restrictions optional collection of board generation restrictions ({@code null} or empty
   *     yields {@link #NONE})
   * @return immutable {@link BoardGenerationRestrictions}
   */
  public static BoardGenerationRestrictions of(
      Collection<BoardGenerationRestriction> restrictions) {
    if (restrictions == null || restrictions.isEmpty()) {
      return NONE;
    }
    EnumSet<BoardGenerationRestriction> set = EnumSet.noneOf(BoardGenerationRestriction.class);
    for (BoardGenerationRestriction restriction : restrictions) {
      if (restriction != null) {
        set.add(restriction);
      }
    }
    return set.isEmpty() ? NONE : new BoardGenerationRestrictions(set);
  }

  /**
   * Creates a {@link BoardGenerationRestrictions} instance containing the supplied flags.
   *
   * @param restrictions varargs board generation restrictions ({@code null} or empty yields
   *     {@link #NONE})
   * @return immutable {@link BoardGenerationRestrictions}
   */
  public static BoardGenerationRestrictions of(BoardGenerationRestriction... restrictions) {
    if (restrictions == null || restrictions.length == 0) {
      return NONE;
    }
    EnumSet<BoardGenerationRestriction> set = EnumSet.noneOf(BoardGenerationRestriction.class);
    for (BoardGenerationRestriction restriction : restrictions) {
      if (restriction != null) {
        set.add(restriction);
      }
    }
    return set.isEmpty() ? NONE : new BoardGenerationRestrictions(set);
  }

  /**
   * Returns {@code true} if the specified {@link BoardGenerationRestriction} is enabled.
   *
   * @param restriction board generation restriction to check
   * @return {@code true} when enabled; {@code false} otherwise
   */
  public boolean isEnabled(BoardGenerationRestriction restriction) {
    return restriction != null && enabled.contains(restriction);
  }

  /**
   * Returns {@code true} when no board generation restrictions are enabled.
   *
   * @return {@code true} if {@link #enabled} is empty
   */
  public boolean isEmpty() {
    return enabled.isEmpty();
  }
}
