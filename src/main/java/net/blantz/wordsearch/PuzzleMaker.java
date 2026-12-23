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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import net.blantz.wordsearch.Puzzle.Placed;

/** Hides words in a grid. The same words, level and seed always make the same puzzle. */
public final class PuzzleMaker {

  static final int TRIES = 200;

  /** A word of this many letters gives a false start of four letters, a shorter one of three. */
  static final int LONG_WORD = 6;

  /** The letters that fill an easy grid: no Q, X or Z, which would stand out. */
  private static final String FILL = "ABCDEFGHIJKLMNOPRSTUVWY";

  private PuzzleMaker() {}

  /**
   * Makes a puzzle.
   *
   * @param topic the topic's id, kept in the puzzle
   * @param level how hard
   * @param seed what the puzzle is drawn from
   * @param words the topic's words, best known first
   * @return the puzzle, with as many of the level's words as could be hidden
   */
  public static Puzzle make(
      final String topic, final Level level, final long seed, final List<Word> words) {
    // Not for secrets: a seeded generator is what makes a puzzle repeatable from its address.
    final Random random = new Random(seed);
    final List<Word> pool = new ArrayList<>(words.subList(0, Math.min(level.pool(), words.size())));
    Collections.shuffle(pool, random);
    final int size = level.size();
    final char[][] grid = new char[size][size];
    final List<Placed> placed = new ArrayList<>();
    for (final Word word : pool) {
      if (placed.size() == level.words()) break;
      if (word.letters().length() > size || clashes(word, placed)) continue;
      place(grid, word, level.ways(), random).ifPresent(placed::add);
    }
    decoys(grid, placed, level, random);
    // Letters of the hidden words hide them better than letters of any kind: every square then
    // looks as if it could be part of an answer.
    final String fill =
        level.wordFill() && !placed.isEmpty()
            ? placed.stream().map(Placed::letters).collect(Collectors.joining())
            : FILL;
    final List<String> rows = new ArrayList<>();
    for (final char[] row : grid) {
      for (int c = 0; c < size; c++) {
        if (row[c] == 0) row[c] = fill.charAt(random.nextInt(fill.length()));
      }
      rows.add(new String(row));
    }
    placed.sort(Comparator.comparing(Placed::label, String.CASE_INSENSITIVE_ORDER));
    return new Puzzle(topic, level.id(), seed, size, rows, placed);
  }

  /** Hides the level's false starts: the first three or four letters of hidden words. */
  private static void decoys(
      final char[][] grid, final List<Placed> placed, final Level level, final Random random) {
    if (placed.isEmpty()) return;
    for (int i = 0; i < level.decoys(); i++) {
      final String letters = placed.get(random.nextInt(placed.size())).letters();
      final String start = letters.substring(0, letters.length() >= LONG_WORD ? 4 : 3);
      place(grid, new Word(start, start), level.ways(), random);
    }
  }

  /** Whether a word is part of one already hidden, or holds one: finding either would be unfair. */
  private static boolean clashes(final Word word, final List<Placed> placed) {
    return placed.stream()
        .anyMatch(
            p -> p.letters().contains(word.letters()) || word.letters().contains(p.letters()));
  }

  private static Optional<Placed> place(
      final char[][] grid, final Word word, final int[][] ways, final Random random) {
    final String letters = word.letters();
    for (int t = 0; t < TRIES; t++) {
      final int[] way = ways[random.nextInt(ways.length)];
      final int row = random.nextInt(grid.length);
      final int col = random.nextInt(grid.length);
      if (fits(grid, way, letters, row, col)) {
        for (int i = 0; i < letters.length(); i++) {
          grid[row + i * way[0]][col + i * way[1]] = letters.charAt(i);
        }
        return Optional.of(new Placed(word.label(), letters, row, col, way[0], way[1]));
      }
    }
    return Optional.empty();
  }

  /** Whether every letter lands in the grid, on an empty square or on its own letter. */
  private static boolean fits(
      final char[][] grid, final int[] way, final String letters, final int row, final int col) {
    for (int i = 0; i < letters.length(); i++) {
      final int r = row + i * way[0];
      final int c = col + i * way[1];
      if (r < 0 || c < 0 || r >= grid.length || c >= grid.length) return false;
      if (grid[r][c] != 0 && grid[r][c] != letters.charAt(i)) return false;
    }
    return true;
  }
}
