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
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import net.blantz.appcommons.Library;
import net.blantz.wordsearch.WordSearchProperties.Topic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * A topic's words: the titles of its biggest articles in the collection, best known first. Asking
 * Qdrant takes a while, so a list is kept: once there is one it is always answered at once, and
 * when it has grown old a new one is fetched behind the scenes.
 */
@Service
public class WordLists {

  private static final Logger LOG = LoggerFactory.getLogger(WordLists.class);

  private final Library qdrant;
  private final WordSearchProperties props;
  private final Clock clock;
  private final Executor background;
  private final Map<String, Kept> kept = new ConcurrentHashMap<>();
  private final Set<String> refreshing = ConcurrentHashMap.newKeySet();
  private final Lock first = new ReentrantLock();

  private record Kept(List<Word> words, Instant at) {}

  @Autowired
  public WordLists(final Library qdrant, final WordSearchProperties props) {
    this(qdrant, props, Clock.systemUTC(), Executors.newVirtualThreadPerTaskExecutor());
  }

  WordLists(
      final Library qdrant,
      final WordSearchProperties props,
      final Clock clock,
      final Executor background) {
    this.qdrant = qdrant;
    this.props = props;
    this.clock = clock;
    this.background = background;
  }

  /** As the app starts: every topic's list is fetched behind the scenes, if the settings say so. */
  @EventListener(ApplicationReadyEvent.class)
  public void warmUp() {
    if (props.warmUp()) props.topics().forEach(t -> background.execute(() -> refresh(t)));
  }

  /**
   * A topic's words, best known first.
   *
   * @throws IOException if Qdrant can't be asked and no earlier list is kept
   * @throws InterruptedException if interrupted while waiting
   */
  public List<Word> words(final Topic topic) throws IOException, InterruptedException {
    final Kept old = kept.get(topic.id());
    if (old == null) return fetch(topic);
    if (!clock.instant().isBefore(old.at().plus(Duration.ofHours(props.cacheHours())))
        && refreshing.add(topic.id())) {
      background.execute(
          () -> {
            try {
              refresh(topic);
            } finally {
              refreshing.remove(topic.id());
            }
          });
    }
    return old.words();
  }

  /** Fetches a topic's list anew; a failure is logged and leaves the list as it was. */
  private void refresh(final Topic topic) {
    try {
      kept.put(topic.id(), new Kept(ask(topic), clock.instant()));
    } catch (final IOException e) {
      LOG.warn("Qdrant can't be asked for {}: {}", topic.id(), e.toString());
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** A topic's first list. One caller at a time: the others then find the list kept. */
  private List<Word> fetch(final Topic topic) throws IOException, InterruptedException {
    first.lock();
    try {
      final Kept there = kept.get(topic.id());
      if (there != null) return there.words();
      final List<Word> fresh = ask(topic);
      kept.put(topic.id(), new Kept(fresh, clock.instant()));
      return fresh;
    } finally {
      first.unlock();
    }
  }

  private List<Word> ask(final Topic topic) throws IOException, InterruptedException {
    final List<String> paths = qdrant.biggestArticles(topic.source(), props.articles());
    final List<String> good = new ArrayList<>();
    final List<Word> candidates = new ArrayList<>();
    final Set<String> seen = new HashSet<>();
    for (final String path : paths) {
      final Optional<Word> word = Titles.word(path);
      if (word.isPresent() && !skipped(word.get()) && seen.add(word.get().letters())) {
        good.add(path);
        candidates.add(word.get());
      }
    }
    final Set<String> inWorld = new HashSet<>(qdrant.without(good, props.realWorldMarkers()));
    final List<Word> words = new ArrayList<>();
    for (int i = 0; i < good.size(); i++) {
      if (inWorld.contains(good.get(i))) words.add(candidates.get(i));
    }
    LOG.info("{}: {} words from {} articles", topic.id(), words.size(), paths.size());
    return List.copyOf(words);
  }

  private boolean skipped(final Word word) {
    return props.skip().stream().anyMatch(word.label()::equalsIgnoreCase);
  }
}
