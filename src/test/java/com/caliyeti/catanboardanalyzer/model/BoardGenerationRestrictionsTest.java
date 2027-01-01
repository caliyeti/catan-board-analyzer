package com.caliyeti.catanboardanalyzer.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BoardGenerationRestrictionsTest {

  @Test
  void noneAndNullInputsNormalizeToEmptyImmutableSet() {
    assertTrue(BoardGenerationRestrictions.NONE.isEmpty());
    assertFalse(
        BoardGenerationRestrictions.NONE.isEnabled(
            BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT));
    assertFalse(BoardGenerationRestrictions.NONE.isEnabled(null));

    assertEquals(BoardGenerationRestrictions.NONE, new BoardGenerationRestrictions(null));
    assertEquals(BoardGenerationRestrictions.NONE, new BoardGenerationRestrictions(Set.of()));
    assertEquals(
        BoardGenerationRestrictions.NONE,
        BoardGenerationRestrictions.of((List<BoardGenerationRestriction>) null));
    assertEquals(BoardGenerationRestrictions.NONE, BoardGenerationRestrictions.of(List.of()));
    assertEquals(
        BoardGenerationRestrictions.NONE,
        BoardGenerationRestrictions.of((BoardGenerationRestriction[]) null));
    assertEquals(BoardGenerationRestrictions.NONE, BoardGenerationRestrictions.of());
    assertEquals(
        BoardGenerationRestrictions.NONE,
        BoardGenerationRestrictions.of(new BoardGenerationRestriction[] {null}));
  }

  @Test
  void ofCopiesDefensivelyFiltersNullsAndTracksEnabledRestrictions() {
    List<BoardGenerationRestriction> mutable = new ArrayList<>();
    mutable.add(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT);
    mutable.add(null);
    mutable.add(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT);

    BoardGenerationRestrictions fromList = BoardGenerationRestrictions.of(mutable);
    BoardGenerationRestrictions fromVarargs =
        BoardGenerationRestrictions.of(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT);

    mutable.clear();

    assertEquals(fromVarargs, fromList);
    assertFalse(fromList.isEmpty());
    assertTrue(fromList.isEnabled(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT));
    assertEquals(
        Set.of(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT), fromList.enabled());
    assertThrows(
        UnsupportedOperationException.class,
        () -> fromList.enabled().add(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT));
  }
}
