package com.lantz.wordsearch;

import com.lantz.wordsearch.WordSearchProperties.Topic;
import java.util.List;

/** Settings and topics for tests. */
final class Fixtures {

  static final Topic TREK = new Topic("star-trek", "Star Trek", "🖖", "memory-alpha");
  static final Topic WARS = new Topic("star-wars", "Star Wars", "🌌", "wookieepedia");

  private Fixtures() {}

  static WordSearchProperties props(final String url, final String key) {
    return props(url, key, List.of("birthday:"), true);
  }

  static WordSearchProperties props(
      final String url, final String key, final List<String> markers, final boolean warmUp) {
    return new WordSearchProperties(
        url, key, "documents", 2, 50, 24, markers, List.of("Trekkie"), warmUp, List.of(TREK, WARS));
  }
}
