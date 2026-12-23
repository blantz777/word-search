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

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import net.blantz.appcommons.ArticleTitles;

/** Turns an article's path in the collection into a word to find, or into nothing. */
public final class Titles {

  static final int MIN_LETTERS = 4;
  static final int MAX_LETTERS = 14;
  static final int MAX_PARTS = 3;

  private static final Pattern DIGIT = Pattern.compile("\\d");
  private static final Pattern SPACES = Pattern.compile("\\s+");
  private static final Pattern MARKS = Pattern.compile("\\p{M}+");
  private static final Pattern NOT_LETTERS = Pattern.compile("[^A-Za-z]");

  private Titles() {}

  /**
   * The word of an article.
   *
   * @param path the article's {@code path}: "memory-alpha/Deanna Troi.md"
   * @return its word, or empty when the article is not about something in the story's world ({@link
   *     ArticleTitles}) or its name makes no good word (a date, too short or too long)
   */
  public static Optional<Word> word(final String path) {
    final Optional<String> name = ArticleTitles.name(path);
    if (name.isEmpty()
        || DIGIT.matcher(name.get()).find()
        || SPACES.split(name.get()).length > MAX_PARTS) {
      return Optional.empty();
    }
    final String title = name.get();
    final String plain =
        MARKS.matcher(Normalizer.normalize(title, Normalizer.Form.NFD)).replaceAll("");
    final String letters = NOT_LETTERS.matcher(plain).replaceAll("").toUpperCase(Locale.ROOT);
    if (letters.length() < MIN_LETTERS || letters.length() > MAX_LETTERS) return Optional.empty();
    return Optional.of(new Word(title, letters));
  }
}
