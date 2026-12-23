/*
 * Copyright (C) 2026 Brian Lantz
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 */
package net.blantz.wordsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class PuzzleControllerTest {

  private static final List<Word> WORDS =
      List.of(
          new Word("Spock", "SPOCK"),
          new Word("Worf", "WORF"),
          new Word("Klingon", "KLINGON"),
          new Word("Phaser", "PHASER"));

  private final WordLists lists = mock(WordLists.class);
  private PuzzleController controller;

  @BeforeEach
  void setUp() {
    controller = new PuzzleController(Fixtures.props("http://x", ""), lists, () -> 777L);
  }

  @Test
  void offersTheTopicsAndTheLevels() {
    final Map<String, Object> choices = controller.choices();
    assertThat(choices.get("topics"))
        .isEqualTo(
            List.of(
                Map.of("id", "star-trek", "label", "Star Trek", "emoji", "🖖"),
                Map.of("id", "star-wars", "label", "Star Wars", "emoji", "🌌")));
    assertThat((List<?>) choices.get("levels"))
        .hasSize(3)
        .first()
        .isEqualTo(
            Map.of(
                "id", "easy", "label", "Easy", "size", 10, "words", 8, "hint", "Across and down"));
  }

  @Test
  void makesAPuzzleFromTheTopicsWords() throws Exception {
    when(lists.words(Fixtures.TREK)).thenReturn(WORDS);

    final ResponseEntity<Object> res = controller.puzzle("star-trek", "easy", 5L);

    assertThat(res.getStatusCode().value()).isEqualTo(200);
    assertThat(res.getBody()).isEqualTo(PuzzleMaker.make("star-trek", Level.EASY, 5, WORDS));
  }

  @Test
  void withoutASeedOneIsDrawn() throws Exception {
    when(lists.words(Fixtures.TREK)).thenReturn(WORDS);
    assertThat(controller.puzzle("star-trek", "hard", null).getBody())
        .isEqualTo(PuzzleMaker.make("star-trek", Level.HARD, 777, WORDS));
  }

  @Test
  void theAppsOwnSeedsAreSmallAndPositive() throws Exception {
    when(lists.words(Fixtures.TREK)).thenReturn(WORDS);
    final PuzzleController real = new PuzzleController(Fixtures.props("http://x", ""), lists);
    for (int i = 0; i < 50; i++) {
      final Puzzle p = (Puzzle) real.puzzle("star-trek", "easy", null).getBody();
      assertThat(p.seed()).isBetween(1L, PuzzleController.MAX_SEED - 1);
    }
  }

  @Test
  void anUnknownTopicOrLevelIsNotFound() throws Exception {
    for (final ResponseEntity<Object> res :
        List.of(
            controller.puzzle("dune", "easy", 1L),
            controller.puzzle(null, "easy", 1L),
            controller.puzzle("star-trek", "impossible", 1L),
            controller.puzzle("star-trek", null, 1L))) {
      assertThat(res.getStatusCode().value()).isEqualTo(404);
      assertThat(res.getBody()).isEqualTo(Map.of("error", "There is no such topic or level."));
    }
  }

  @Test
  void whenTheWordsCantBeFetchedThePageIsToldToTryAgain() throws Exception {
    when(lists.words(Fixtures.TREK)).thenThrow(new IOException("Qdrant error: HTTP 500"));
    final ResponseEntity<Object> res = controller.puzzle("star-trek", "easy", 1L);
    assertThat(res.getStatusCode().value()).isEqualTo(503);
    assertThat(res.getBody())
        .isEqualTo(
            Map.of("error", "The word list can't be reached right now. Try again in a moment."));
  }

  @Test
  void aTopicWithTooFewWordsMakesNoPuzzle() throws Exception {
    when(lists.words(Fixtures.WARS)).thenReturn(WORDS.subList(0, 3));
    final ResponseEntity<Object> res = controller.puzzle("star-wars", "easy", 1L);
    assertThat(res.getStatusCode().value()).isEqualTo(503);
    assertThat(res.getBody())
        .isEqualTo(Map.of("error", "This topic has too few words for a puzzle."));
  }
}
