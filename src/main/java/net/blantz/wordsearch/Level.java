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

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** How hard a puzzle is: its size, how many words it hides, which ways they run, how well known. */
public enum Level {
  /** Small, across and down, the best-known names only, among letters of any kind. */
  EASY("Easy", 10, 8, 2, 60, false, 0, "Across and down"),
  /** Every way, backwards included, among letters taken from the words themselves. */
  MEDIUM("Medium", 13, 12, 8, 150, true, 0, "Every direction, backwards too"),
  /**
   * Bigger, lesser-known names too, and false starts: the first letters of words, going nowhere.
   */
  HARD("Hard", 16, 18, 8, 300, true, 8, "Every direction, backwards too, with false starts");

  /** The ways a word may run, as row and column steps; a level uses the first few. */
  private static final int[][] WAYS = {
    {0, 1}, {1, 0}, {1, 1}, {-1, 1}, {0, -1}, {-1, 0}, {-1, -1}, {1, -1}
  };

  private final String label;
  private final int size;
  private final int words;
  private final int ways;
  private final int pool;
  private final boolean wordFill;
  private final int decoys;
  private final String hint;

  Level(
      final String label,
      final int size,
      final int words,
      final int ways,
      final int pool,
      final boolean wordFill,
      final int decoys,
      final String hint) {
    this.label = label;
    this.size = size;
    this.words = words;
    this.ways = ways;
    this.pool = pool;
    this.wordFill = wordFill;
    this.decoys = decoys;
    this.hint = hint;
  }

  /** The level with this id ("easy"). */
  public static Optional<Level> of(final @Nullable String id) {
    return Arrays.stream(values()).filter(l -> l.id().equals(id)).findFirst();
  }

  public String id() {
    return name().toLowerCase(Locale.ROOT);
  }

  public String label() {
    return label;
  }

  /** The grid's rows, and its columns. */
  public int size() {
    return size;
  }

  /** How many words are hidden. */
  public int words() {
    return words;
  }

  /** Words are drawn from this many of the topic's best-known ones. */
  public int pool() {
    return pool;
  }

  /** Whether the squares between the words are filled with the hidden words' own letters. */
  public boolean wordFill() {
    return wordFill;
  }

  /** How many false starts are hidden: the first letters of a hidden word, going nowhere. */
  public int decoys() {
    return decoys;
  }

  public String hint() {
    return hint;
  }

  /** The ways a word may run at this level: {row step, column step} each. */
  public int[][] ways() {
    return Arrays.copyOf(WAYS, ways);
  }
}
