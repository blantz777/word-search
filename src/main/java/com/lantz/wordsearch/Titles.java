package com.lantz.wordsearch;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns an article's path in the collection into a word to find, or into nothing. */
public final class Titles {

  static final int MIN_LETTERS = 4;
  static final int MAX_LETTERS = 14;
  static final int MAX_PARTS = 3;

  private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z]{1,5}$");
  private static final Pattern BRACKETS = Pattern.compile("^(.*\\S)\\s*\\(([^()]*)\\)$");

  /** A bracket that says the article is about a work, not something in the story's world. */
  private static final Pattern MEDIA =
      Pattern.compile(
          "(?i)episode|podcast|film|novel|comic|dvd|blu-ray|vhs|game|soundtrack|series|magazine"
              + "|book|album|audio|video|disambiguation|real world");

  /** Titles that are lists, indexes or the franchise's own name. */
  private static final Pattern NOT_A_THING =
      Pattern.compile(
          "(?i)^(list of|timeline of|unnamed|character index|star trek|star wars|depicting)\\b");

  private static final Pattern DIGIT = Pattern.compile("\\d");
  private static final Pattern SPACES = Pattern.compile("\\s+");
  private static final Pattern MARKS = Pattern.compile("\\p{M}+");
  private static final Pattern NOT_LETTERS = Pattern.compile("[^A-Za-z]");

  private Titles() {}

  /**
   * The word of an article.
   *
   * @param path the article's {@code path}: "memory-alpha/Deanna Troi.md"
   * @return its word, or empty when the title makes no good one (a list, an episode, a date, too
   *     short or too long)
   */
  public static Optional<Word> word(final String path) {
    String title = EXTENSION.matcher(path.substring(path.lastIndexOf('/') + 1)).replaceFirst("");
    final int anchor = title.indexOf('#');
    if (anchor >= 0) title = title.substring(0, anchor);
    if (title.endsWith("_Legends")) title = title.substring(0, title.length() - 8);
    // A title kept as its web address has underscores for its spaces.
    if (title.indexOf(' ') < 0) title = title.replace('_', ' ');
    // Any other underscore stood for a colon or a slash: a subtitle or a subpage.
    if (title.indexOf('_') >= 0) return Optional.empty();
    for (Matcher m = BRACKETS.matcher(title); m.matches(); m = BRACKETS.matcher(title)) {
      if (MEDIA.matcher(m.group(2)).find()) return Optional.empty();
      title = m.group(1);
    }
    title = title.strip();
    if (NOT_A_THING.matcher(title).find()
        || DIGIT.matcher(title).find()
        || SPACES.split(title).length > MAX_PARTS) {
      return Optional.empty();
    }
    final String plain =
        MARKS.matcher(Normalizer.normalize(title, Normalizer.Form.NFD)).replaceAll("");
    final String letters = NOT_LETTERS.matcher(plain).replaceAll("").toUpperCase(Locale.ROOT);
    if (letters.length() < MIN_LETTERS || letters.length() > MAX_LETTERS) return Optional.empty();
    return Optional.of(new Word(title, letters));
  }
}
