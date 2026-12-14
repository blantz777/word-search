package com.lantz.wordsearch;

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
