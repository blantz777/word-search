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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import net.blantz.appcommons.Library;
import org.junit.jupiter.api.Test;

class WordListsTest {

  private static final List<String> PATHS =
      List.of(
          "memory-alpha/Spock.md",
          "memory-alpha/Caretaker (episode).md",
          "memory-alpha/Rick Berman.md",
          "memory-alpha/Trekkie.md",
          "memory-alpha/Worf.md",
          "memory-alpha/Spock (mirror).md",
          "memory-alpha/Klingon.md");

  private static final Map<String, String> STARTS =
      Map.of(
          "memory-alpha/Spock.md", "# Spock\n\nspecies: Vulcan",
          "memory-alpha/Rick Berman.md", "# Rick Berman\n\nbirthday: 25 December 1945");

  private final Library qdrant = mock(Library.class);
  private final AtomicReference<Instant> now =
      new AtomicReference<>(Instant.parse("2026-12-14T12:00:00Z"));
  private final Clock clock =
      new Clock() {
        @Override
        public Instant instant() {
          return now.get();
        }

        @Override
        public ZoneOffset getZone() {
          return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(final java.time.ZoneId zone) {
          return this;
        }
      };
  private final List<Runnable> later = new ArrayList<>();

  private WordLists lists(final Executor background) {
    return new WordLists(qdrant, Fixtures.props("http://x", ""), clock, background);
  }

  private void qdrantAnswers() throws Exception {
    when(qdrant.biggestArticles("memory-alpha", 50)).thenReturn(PATHS);
    when(qdrant.firstChunks(any())).thenReturn(STARTS);
    // The library's own filter, over the first chunks given above.
    when(qdrant.without(any(), any())).thenCallRealMethod();
  }

  @Test
  void aTopicsWordsAreItsArticlesTitlesBestKnownFirst() throws Exception {
    qdrantAnswers();

    assertThat(lists(Runnable::run).words(Fixtures.TREK))
        .containsExactly(
            new Word("Spock", "SPOCK"), new Word("Worf", "WORF"), new Word("Klingon", "KLINGON"));

    // Only the titles that make words are asked about: no episode, no skipped title, no double.
    verify(qdrant)
        .firstChunks(
            List.of(
                "memory-alpha/Spock.md",
                "memory-alpha/Rick Berman.md",
                "memory-alpha/Worf.md",
                "memory-alpha/Klingon.md"));
  }

  @Test
  void withoutMarkersNoFirstChunksAreAskedFor() throws Exception {
    qdrantAnswers();
    final WordLists lists =
        new WordLists(
            qdrant, Fixtures.props("http://x", "", List.of(), true), clock, Runnable::run);

    assertThat(lists.words(Fixtures.TREK)).extracting(Word::label).contains("Rick Berman");
    verify(qdrant, never()).firstChunks(any());
  }

  @Test
  void aListIsKeptAndAnOldOneIsFetchedAnewBehindTheScenes() throws Exception {
    qdrantAnswers();
    final WordLists lists = lists(later::add);
    final List<Word> first = lists.words(Fixtures.TREK);

    now.set(now.get().plus(Duration.ofHours(23)));
    assertThat(lists.words(Fixtures.TREK)).isSameAs(first);
    assertThat(later).isEmpty();
    verify(qdrant, times(1)).biggestArticles("memory-alpha", 50);

    // Grown old: still answered at once, and fetched anew once, however often it is asked for.
    now.set(now.get().plus(Duration.ofHours(1)));
    when(qdrant.biggestArticles("memory-alpha", 50)).thenReturn(List.of("memory-alpha/Quark.md"));
    assertThat(lists.words(Fixtures.TREK)).isSameAs(first);
    assertThat(lists.words(Fixtures.TREK)).isSameAs(first);
    assertThat(later).hasSize(1);

    later.remove(0).run();
    assertThat(lists.words(Fixtures.TREK)).containsExactly(new Word("Quark", "QUARK"));
    assertThat(later).isEmpty();
  }

  @Test
  void whenQdrantCantBeAskedTheOldListStays() throws Exception {
    qdrantAnswers();
    final WordLists lists = lists(Runnable::run);
    final List<Word> first = lists.words(Fixtures.TREK);

    now.set(now.get().plus(Duration.ofHours(25)));
    when(qdrant.biggestArticles("memory-alpha", 50)).thenThrow(new IOException("down"));
    assertThat(lists.words(Fixtures.TREK)).isSameAs(first);
    assertThat(lists.words(Fixtures.TREK)).isSameAs(first);
    verify(qdrant, times(3)).biggestArticles("memory-alpha", 50);
  }

  @Test
  void anInterruptedRefreshKeepsTheOldListAndTheInterrupt() throws Exception {
    qdrantAnswers();
    final WordLists lists = lists(Runnable::run);
    final List<Word> first = lists.words(Fixtures.TREK);

    now.set(now.get().plus(Duration.ofHours(25)));
    when(qdrant.biggestArticles("memory-alpha", 50)).thenThrow(new InterruptedException());
    assertThat(lists.words(Fixtures.TREK)).isSameAs(first);
    assertThat(Thread.interrupted()).isTrue();
  }

  @Test
  void withNoListYetAFailureIsTheCallers() throws Exception {
    when(qdrant.biggestArticles("memory-alpha", 50)).thenThrow(new IOException("down"));
    assertThatThrownBy(() -> lists(Runnable::run).words(Fixtures.TREK))
        .isInstanceOf(IOException.class)
        .hasMessage("down");
  }

  @Test
  void asTheAppStartsEveryTopicsListIsFetched() throws Exception {
    qdrantAnswers();
    when(qdrant.biggestArticles("wookieepedia", 50)).thenThrow(new IOException("down"));
    final WordLists lists = lists(Runnable::run);

    lists.warmUp();

    verify(qdrant).biggestArticles("memory-alpha", 50);
    verify(qdrant).biggestArticles("wookieepedia", 50);
    assertThat(lists.words(Fixtures.TREK)).hasSize(3);
    verify(qdrant, times(1)).biggestArticles("memory-alpha", 50);
  }

  @Test
  void theWarmUpCanBeTurnedOff() throws Exception {
    new WordLists(qdrant, Fixtures.props("http://x", "", List.of(), false), clock, Runnable::run)
        .warmUp();
    verify(qdrant, never()).biggestArticles(any(), anyInt());
  }

  @Test
  void twoFirstCallersAskQdrantOnce() throws Exception {
    final CountDownLatch asked = new CountDownLatch(1);
    final CountDownLatch answer = new CountDownLatch(1);
    when(qdrant.biggestArticles("memory-alpha", 50))
        .thenAnswer(
            call -> {
              asked.countDown();
              answer.await();
              return PATHS;
            });
    when(qdrant.firstChunks(any())).thenReturn(STARTS);
    final WordLists lists = lists(Runnable::run);
    final List<List<Word>> got = java.util.Collections.synchronizedList(new ArrayList<>());
    final Runnable caller =
        () -> {
          try {
            got.add(lists.words(Fixtures.TREK));
          } catch (final IOException | InterruptedException e) {
            throw new IllegalStateException(e);
          }
        };
    final Thread one = new Thread(caller);
    one.start();
    asked.await();
    final Thread two = new Thread(caller);
    two.start();
    while (two.getState() != Thread.State.WAITING) Thread.onSpinWait();
    answer.countDown();
    one.join();
    two.join();

    assertThat(got).hasSize(2);
    assertThat(got.get(0)).isSameAs(got.get(1));
    verify(qdrant, times(1)).biggestArticles("memory-alpha", 50);
  }

  @Test
  void theAppsOwnListsUseTheRealClock() throws Exception {
    qdrantAnswers();
    final WordLists lists = new WordLists(qdrant, Fixtures.props("http://x", ""));
    assertThat(lists.words(Fixtures.TREK)).isSameAs(lists.words(Fixtures.TREK));
  }
}
