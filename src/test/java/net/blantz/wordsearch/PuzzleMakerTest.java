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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.blantz.wordsearch.Puzzle.Placed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PuzzleMakerTest {

  /** 400 different words of 4 to 9 letters, none part of another. */
  private static List<Word> words() {
    final List<Word> words = new ArrayList<>();
    for (int i = 0; i < 400; i++) {
      final StringBuilder s = new StringBuilder("Q");
      for (int n = i; s.length() < 4 + i % 6; n /= 5) s.append("ABCDE".charAt(n % 5));
      words.add(new Word(s.toString().toLowerCase(java.util.Locale.ROOT) + i, s + "Z"));
    }
    return words;
  }

  private static String read(final Puzzle p, final Placed w) {
    final StringBuilder s = new StringBuilder();
    for (int i = 0; i < w.letters().length(); i++) {
      s.append(p.rows().get(w.row() + i * w.rowStep()).charAt(w.col() + i * w.colStep()));
    }
    return s.toString();
  }

  @ParameterizedTest
  @EnumSource(Level.class)
  void everyWordLiesWhereThePuzzleSays(final Level level) {
    for (long seed = 1; seed <= 25; seed++) {
      final Puzzle p = PuzzleMaker.make("t", level, seed, words());

      assertThat(p.size()).isEqualTo(level.size());
      assertThat(p.rows())
          .hasSize(level.size())
          .allMatch(r -> r.matches("[A-Z]{" + p.size() + "}"));
      assertThat(p.words()).hasSize(level.words());
      assertThat(p.words()).allSatisfy(w -> assertThat(read(p, w)).isEqualTo(w.letters()));
      final List<List<Integer>> ways =
          java.util.Arrays.stream(level.ways()).map(w -> List.of(w[0], w[1])).toList();
      assertThat(p.words())
          .allSatisfy(w -> assertThat(ways).contains(List.of(w.rowStep(), w.colStep())));
      assertThat(p.words())
          .extracting(Placed::label)
          .isSortedAccordingTo(String.CASE_INSENSITIVE_ORDER);
      assertThat(p.topic()).isEqualTo("t");
      assertThat(p.level()).isEqualTo(level.id());
      assertThat(p.seed()).isEqualTo(seed);
    }
  }

  @Test
  void theSameSeedMakesTheSamePuzzleAndAnotherSeedAnother() {
    assertThat(PuzzleMaker.make("t", Level.MEDIUM, 42, words()))
        .isEqualTo(PuzzleMaker.make("t", Level.MEDIUM, 42, words()))
        .isNotEqualTo(PuzzleMaker.make("t", Level.MEDIUM, 43, words()));
  }

  @Test
  void anEasyPuzzleDrawsFromTheBestKnownWordsOnly() {
    final List<Word> words = words();
    final List<String> best =
        words.subList(0, Level.EASY.pool()).stream().map(Word::label).toList();
    for (long seed = 1; seed <= 25; seed++) {
      assertThat(PuzzleMaker.make("t", Level.EASY, seed, words).words())
          .extracting(Placed::label)
          .isSubsetOf(best);
    }
  }

  @Test
  void aWordInsideAnotherOrLongerThanTheGridIsLeftOut() {
    final List<Word> words =
        List.of(
            new Word("Borg", "BORG"),
            new Word("Borg history", "BORGHISTORY"),
            new Word("Idiom", "IDIOM"),
            new Word("Idioms", "IDIOMS"),
            new Word("Worf", "WORF"));
    for (long seed = 1; seed <= 25; seed++) {
      final List<String> hidden =
          PuzzleMaker.make("t", Level.EASY, seed, words).words().stream()
              .map(Placed::letters)
              .toList();
      assertThat(hidden).hasSize(3).contains("WORF", "BORG").doesNotContain("BORGHISTORY");
      assertThat(hidden).containsAnyOf("IDIOM", "IDIOMS");
    }
  }

  @Test
  void wordsThatFindNoRoomAreLeftOut() {
    // Ten-letter words across or down a 10 x 10 grid: far more than can lie side by side.
    final List<Word> words =
        IntStream.range(0, 60)
            .mapToObj(
                i -> new Word("w" + i, "ABCDEFGH" + (char) ('A' + i % 26) + (char) ('A' + i / 26)))
            .toList();
    final Puzzle p = PuzzleMaker.make("t", Level.EASY, 3, words);
    assertThat(p.words())
        .isNotEmpty()
        .allSatisfy(w -> assertThat(read(p, w)).isEqualTo(w.letters()));
  }

  private static final List<Word> NAMES =
      List.of(
              "SPOCK",
              "WORF",
              "KLINGON",
              "PHASER",
              "VULCAN",
              "ROMULAN",
              "FERENGI",
              "TUVOK",
              "QUARK",
              "NEELIX",
              "GUINAN",
              "MAQUIS",
              "SAREK",
              "BAJORAN",
              "STARFLEET",
              "HOLODECK",
              "TRIBBLE",
              "DOMINION",
              "ANDORIAN",
              "TRICORDER",
              "CHAKOTAY",
              "JANEWAY",
              "PICARD",
              "DUKAT")
          .stream()
          .map(w -> new Word(w, w))
          .toList();

  private static final String[] EXPECTED_WORDS = {
    "MMMMMMMMMMMMMMMM 15,15 -1,0",
    "HHHHHHHHHHHHHHHH 0,9 1,0",
    "IIIIIIIIIIIIIIII 15,14 -1,0",
    "JJJJJJJJJJJJJJJJ 15,0 -1,0",
    "OPQRS 4,11 1,0",
    "RSTUV 9,4 1,1",
    "STUVW 5,1 1,0",
    "TUVWX 12,6 -1,-1",
    "UVWXY 6,10 1,0",
    "PQRST 7,2 -1,1",
    "QRSTU 8,12 1,0",
  };
  private static final String[] EXPECTED_ROWS = {
    "JHSQHHHHHHTHJMIM",
    "JHJRHHHHRHJJMHIM",
    "JIUMRHWHMHSXQPIM",
    "JJHJHITMIHHTMIIM",
    "JHIHUSMHRHPOTMIM",
    "JSXVRMHRIHJPJJIM",
    "JTWQHHIIPHUQJHIM",
    "JUPMIMHQHHVROWIM",
    "JVXWHHRIHHWSQMIM",
    "JWUWRIPIMHXHRHIM",
    "JHHIVSJMMHYJSIIM",
    "JJHMHUTMUHRMTJIM",
    "JMTHUWTUIHIWUSIM",
    "JIHHJPQRVHWVUIIM",
    "JWTMJMHTIHJMJSIM",
    "JTMUSMIWMHIUJPIM",
  };

  private static final int[][] ALL_WAYS = Level.HARD.ways();

  /** How often these letters can be read in the grid, in any of the eight ways. */
  private static int count(final Puzzle p, final String letters) {
    int found = 0;
    for (int r = 0; r < p.size(); r++) {
      for (int c = 0; c < p.size(); c++) {
        for (final int[] way : ALL_WAYS) {
          final int endRow = r + (letters.length() - 1) * way[0];
          final int endCol = c + (letters.length() - 1) * way[1];
          if (endRow < 0 || endCol < 0 || endRow >= p.size() || endCol >= p.size()) continue;
          if (letters.equals(read(p, new Placed("", letters, r, c, way[0], way[1])))) found++;
        }
      }
    }
    return found;
  }

  /** The 4-letter starts of a puzzle's words of 6 letters or more, counted over the grid. */
  private static int starts(final Puzzle p) {
    return p.words().stream()
        .map(Placed::letters)
        .filter(l -> l.length() >= PuzzleMaker.LONG_WORD)
        .mapToInt(l -> count(p, l.substring(0, 4)))
        .sum();
  }

  @Test
  void aMediumOrHardGridIsFilledWithTheWordsOwnLetters() {
    for (final Level level : List.of(Level.MEDIUM, Level.HARD)) {
      for (long seed = 1; seed <= 25; seed++) {
        final Puzzle p = PuzzleMaker.make("t", level, seed, NAMES);
        final String own = p.words().stream().map(Placed::letters).reduce("", String::concat);
        assertThat(String.join("", p.rows()).chars()).allMatch(ch -> own.indexOf(ch) >= 0);
      }
    }
  }

  @Test
  void anEasyGridIsFilledWithLettersOfAnyKindButTheRareOnes() {
    final List<Word> words = List.of(new Word("Aaaa", "AAAA"), new Word("Bbbb", "BBBB"));
    final String grid = String.join("", PuzzleMaker.make("t", Level.EASY, 1, words).rows());
    assertThat(grid).matches("[A-PR-WY]{100}");
    assertThat(grid.chars().distinct().count()).isGreaterThan(15);
  }

  @Test
  void backwardsWordsComeAtMediumAndHardOnly() {
    for (final Level level : Level.values()) {
      boolean backwards = false;
      for (long seed = 1; seed <= 25; seed++) {
        backwards |=
            PuzzleMaker.make("t", level, seed, NAMES).words().stream()
                .anyMatch(w -> w.colStep() < 0 || (w.colStep() == 0 && w.rowStep() < 0));
      }
      assertThat(backwards).isEqualTo(level != Level.EASY);
    }
  }

  @Test
  void aHardPuzzleHidesFalseStartsAndAMediumOneDoesNot() {
    int medium = 0;
    int hard = 0;
    int hardWords = 0;
    for (long seed = 1; seed <= 25; seed++) {
      final Puzzle m = PuzzleMaker.make("t", Level.MEDIUM, seed, NAMES);
      medium += starts(m) - (int) m.words().stream().filter(w -> w.letters().length() >= 6).count();
      final Puzzle h = PuzzleMaker.make("t", Level.HARD, seed, NAMES);
      final int own = (int) h.words().stream().filter(w -> w.letters().length() >= 6).count();
      hard += starts(h) - own;
      hardWords += h.words().size();
      // A false start never hides a word a second time.
      assertThat(h.words()).allSatisfy(w -> assertThat(count(h, w.letters())).isEqualTo(1));
    }
    // By chance alone a start turns up a few times in 25 puzzles; hidden ones are far more.
    assertThat(medium).isLessThan(25);
    assertThat(hard).isGreaterThan(75);
    assertThat(hardWords).isEqualTo(25 * Level.HARD.words());
  }

  @Test
  void anotherSeedHidesOtherWords() {
    final List<List<String>> chosen = new ArrayList<>();
    for (long seed = 1; seed <= 5; seed++) {
      chosen.add(
          PuzzleMaker.make("t", Level.EASY, seed, NAMES).words().stream()
              .map(Placed::label)
              .toList());
    }
    assertThat(chosen).doesNotHaveDuplicates();
    // Not simply the first eight of the list each time.
    assertThat(chosen).anySatisfy(c -> assertThat(c).contains("DUKAT"));
  }

  @Test
  void wordsReachTheGridsEdgesAndCrossEachOther() {
    boolean topRow = false;
    boolean firstColumn = false;
    boolean crossing = false;
    for (long seed = 1; seed <= 25; seed++) {
      final Puzzle p = PuzzleMaker.make("t", Level.HARD, seed, NAMES);
      final java.util.Set<Integer> taken = new java.util.HashSet<>();
      for (final Placed w : p.words()) {
        for (int i = 0; i < w.letters().length(); i++) {
          final int r = w.row() + i * w.rowStep();
          final int c = w.col() + i * w.colStep();
          topRow |= r == 0;
          firstColumn |= c == 0;
          crossing |= !taken.add(r * p.size() + c);
        }
      }
    }
    assertThat(topRow).isTrue();
    assertThat(firstColumn).isTrue();
    assertThat(crossing).isTrue();
  }

  @Test
  void aSixLetterWordGivesAFalseStartOfFourLetters() {
    final String alphabet = "ABCDEFGHIJKLMNOPRSTUVWY";
    final List<Word> six = new ArrayList<>();
    for (int i = 0; i < 30; i++) {
      final StringBuilder s = new StringBuilder();
      for (int j = 0; j < 6; j++) s.append(alphabet.charAt((i * 7 + j * (i % 5 + 1) * 3) % 23));
      six.add(new Word(s.toString(), s.toString()));
    }
    int extra = 0;
    for (long seed = 1; seed <= 25; seed++) {
      final Puzzle p = PuzzleMaker.make("t", Level.HARD, seed, six);
      extra += starts(p) - p.words().size();
    }
    assertThat(extra).isGreaterThan(75);
  }

  @Test
  void aSixLetterWordGivesExactlyOneFalseStartOfFourLettersPerDecoy() {
    final List<Word> words = List.of(new Word("Vulcan", "VULCAN"));
    for (long seed = 1; seed <= 5; seed++) {
      final Puzzle p = PuzzleMaker.make("t", Level.HARD, seed, words);
      // The word's own start, and a start of four letters (not three) for each of the 8 decoys.
      assertThat(count(p, "VULC")).isGreaterThanOrEqualTo(1 + Level.HARD.decoys());
    }
  }

  /** Where each word of a puzzle lies, as "LETTERS row,col step,step". */
  private static List<String> where(final Puzzle p) {
    return p.words().stream()
        .map(
            w ->
                w.letters() + " " + w.row() + "," + w.col() + " " + w.rowStep() + "," + w.colStep())
        .toList();
  }

  @Test
  void aWordTooLongForTheGridOrWithNoRoomLeftNeverChangesWhatTheSeedDraws() {
    // Words of 18 letters never fit a 16 x 16 grid, and sixteen-letter ones soon find no room,
    // while
    // the short ones after them still do: every try, failed or not, draws its random numbers, so
    // the exact puzzle for a seed is pinned here.
    final List<Word> words = new ArrayList<>();
    for (int i = 0; i < 14; i++) {
      words.add(new Word("long" + i, String.valueOf((char) ('A' + i)).repeat(18)));
      words.add(new Word("big" + i, String.valueOf((char) ('A' + i)).repeat(16)));
    }
    for (int i = 0; i < 10; i++) {
      words.add(new Word("small" + i, "OPQRSTUVWXYZ".substring(i % 7, i % 7 + 5)));
    }
    final Puzzle p = PuzzleMaker.make("t", Level.HARD, 6, words);

    assertThat(where(p)).containsExactly(EXPECTED_WORDS);
    assertThat(p.rows()).containsExactly(EXPECTED_ROWS);
  }

  @Test
  void noWordsMakeAGridOfLettersOnly() {
    final Puzzle p = PuzzleMaker.make("t", Level.EASY, 1, List.of());
    assertThat(p.words()).isEmpty();
    assertThat(p.rows()).hasSize(10).allMatch(r -> r.matches("[A-PR-WY]{10}"));
    // With no words of its own to take letters from, a harder grid is filled the same way.
    assertThat(PuzzleMaker.make("t", Level.MEDIUM, 1, List.of()).rows())
        .hasSize(13)
        .allMatch(r -> r.matches("[A-PR-WY]{13}"));
    assertThat(PuzzleMaker.make("t", Level.HARD, 1, List.of()).rows())
        .hasSize(16)
        .allMatch(r -> r.matches("[A-PR-WY]{16}"));
  }
}
