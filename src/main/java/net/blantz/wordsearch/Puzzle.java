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

import java.util.List;

/**
 * A word search.
 *
 * @param topic its topic's id
 * @param level its level's id
 * @param seed what it was drawn from: the same topic, level and seed make the same puzzle
 * @param size its rows, and its columns
 * @param rows its letters, one string per row
 * @param words the hidden words, by label
 */
public record Puzzle(
    String topic, String level, long seed, int size, List<String> rows, List<Placed> words) {

  /**
   * A hidden word and where it lies.
   *
   * @param label as shown in the list
   * @param letters as it lies in the grid
   * @param row its first letter's row, from 0
   * @param col its first letter's column, from 0
   * @param rowStep the row of each next letter: -1, 0 or 1
   * @param colStep the column of each next letter: -1, 0 or 1
   */
  public record Placed(String label, String letters, int row, int col, int rowStep, int colStep) {}
}
