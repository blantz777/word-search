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

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongSupplier;
import net.blantz.wordsearch.WordSearchProperties.Topic;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The page's API: the topics and levels on offer, and a puzzle. */
@RestController
@RequestMapping("/api")
public class PuzzleController {

  /** A topic with fewer words than this makes no puzzle. */
  static final int MIN_WORDS = 4;

  static final long MAX_SEED = 1_000_000;

  private static final Logger LOG = LoggerFactory.getLogger(PuzzleController.class);

  private final WordSearchProperties props;
  private final WordLists lists;
  private final LongSupplier seeds;

  @Autowired
  public PuzzleController(final WordSearchProperties props, final WordLists lists) {
    this(props, lists, () -> ThreadLocalRandom.current().nextLong(1, MAX_SEED));
  }

  PuzzleController(
      final WordSearchProperties props, final WordLists lists, final LongSupplier seeds) {
    this.props = props;
    this.lists = lists;
    this.seeds = seeds;
  }

  /** What the page offers: the topics and the levels. */
  @GetMapping("/choices")
  public Map<String, Object> choices() {
    final Map<String, Object> view = new LinkedHashMap<>();
    view.put(
        "topics",
        props.topics().stream()
            .map(t -> Map.of("id", t.id(), "label", t.label(), "emoji", t.emoji()))
            .toList());
    view.put(
        "levels",
        Arrays.stream(Level.values())
            .map(
                l ->
                    Map.of(
                        "id", l.id(),
                        "label", l.label(),
                        "size", l.size(),
                        "words", l.words(),
                        "hint", l.hint()))
            .toList());
    return view;
  }

  /**
   * A puzzle. The same topic, level and seed give the same puzzle for as long as the topic's word
   * list stays the same; without a seed a new one is drawn.
   */
  @GetMapping("/puzzle")
  public ResponseEntity<Object> puzzle(
      @RequestParam(required = false) final @Nullable String topic,
      @RequestParam(required = false) final @Nullable String level,
      @RequestParam(required = false) final @Nullable Long seed)
      throws InterruptedException {
    final Optional<Topic> chosen = props.topic(topic);
    final Optional<Level> hard = Level.of(level);
    if (chosen.isEmpty() || hard.isEmpty()) {
      return error(HttpStatus.NOT_FOUND, "There is no such topic or level.");
    }
    final List<Word> words;
    try {
      words = lists.words(chosen.get());
    } catch (final IOException e) {
      LOG.warn("No words for {}: {}", chosen.get().id(), e.toString());
      return error(
          HttpStatus.SERVICE_UNAVAILABLE,
          "The word list can't be reached right now. Try again in a moment.");
    }
    if (words.size() < MIN_WORDS) {
      return error(HttpStatus.SERVICE_UNAVAILABLE, "This topic has too few words for a puzzle.");
    }
    return ResponseEntity.ok(
        PuzzleMaker.make(
            chosen.get().id(), hard.get(), seed == null ? seeds.getAsLong() : seed, words));
  }

  private static ResponseEntity<Object> error(final HttpStatus status, final String message) {
    return ResponseEntity.status(status).body(Map.of("error", message));
  }
}
