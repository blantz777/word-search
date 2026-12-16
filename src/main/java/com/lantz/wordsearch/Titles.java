package com.lantz.wordsearch;

import com.lantz.appcommons.ArticleTitles;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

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
