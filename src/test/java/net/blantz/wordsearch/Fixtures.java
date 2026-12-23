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
import net.blantz.wordsearch.WordSearchProperties.Topic;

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
