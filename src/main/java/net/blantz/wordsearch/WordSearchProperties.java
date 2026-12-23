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
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Word Search's settings ({@code word-search.*}).
 *
 * @param qdrantUrl Qdrant's REST address
 * @param qdrantApiKey its API key; blank sends none
 * @param collection the collection (or alias) the words come from
 * @param timeoutSeconds how long one Qdrant request may take
 * @param articles how many of a topic's biggest articles are asked for
 * @param cacheHours how long a topic's word list is kept
 * @param realWorldMarkers an article whose first chunk has one of these is left out
 * @param skip titles that are never words, whatever their case
 * @param warmUp whether every topic's list is asked for as the app starts
 * @param topics the topics on offer
 */
@ConfigurationProperties(prefix = "word-search")
public record WordSearchProperties(
    @DefaultValue("http://localhost:6333") String qdrantUrl,
    @DefaultValue("") String qdrantApiKey,
    @DefaultValue("documents") String collection,
    @DefaultValue("15") long timeoutSeconds,
    @DefaultValue("600") int articles,
    @DefaultValue("24") long cacheHours,
    @DefaultValue("") List<String> realWorldMarkers,
    @DefaultValue("") List<String> skip,
    @DefaultValue("true") boolean warmUp,
    @DefaultValue List<Topic> topics) {

  /** Lists that are never null and never change. */
  public WordSearchProperties {
    realWorldMarkers = List.copyOf(realWorldMarkers);
    skip = List.copyOf(skip);
    topics = List.copyOf(topics);
  }

  /**
   * A topic: one {@code source} of the collection.
   *
   * @param id its name in a puzzle's address
   * @param label its name on the page
   * @param emoji its picture on the page
   * @param source the {@code source} payload value of its chunks
   */
  public record Topic(String id, String label, String emoji, String source) {}

  /** The topic with this id. */
  public Optional<Topic> topic(final @Nullable String id) {
    return topics.stream().filter(t -> t.id().equals(id)).findFirst();
  }
}
