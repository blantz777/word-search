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

import net.blantz.wordsearch.WordSearchProperties.Topic;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Given here, not by @DynamicPropertySource: the imports of application.properties are resolved
// before a dynamic property exists, and the test must not read this machine's cluster file or
// secrets.
@SpringBootTest(
    properties = {
      "cluster.config=/nonexistent/cluster.properties",
      "cluster.secrets=/nonexistent/ai-secrets/",
      "word-search.warm-up=false"
    })
class WordSearchApplicationTest {

  @Autowired private PuzzleController controller;
  @Autowired private WordSearchProperties props;

  @Test
  void startsWithItsTopicsAndLevels() {
    assertThat(controller.choices()).containsKeys("topics", "levels");
    assertThat(props.topics())
        .extracting(Topic::id)
        .containsExactly("star-trek", "star-wars", "marvel", "arrowverse");
    assertThat(props.topic("star-trek"))
        .contains(new Topic("star-trek", "Star Trek", "🖖", "memory-alpha"));
    assertThat(props.topic("dune")).isEmpty();
  }

  @Test
  void theWordsComeFromTheClustersQdrant() {
    assertThat(props.qdrantUrl()).isEqualTo("http://10.0.0.254:6333");
    assertThat(props.qdrantApiKey()).isEmpty();
    assertThat(props.collection()).isEqualTo("documents");
    assertThat(props.timeoutSeconds()).isEqualTo(90);
    assertThat(props.articles()).isEqualTo(500);
    assertThat(props.cacheHours()).isEqualTo(24);
    assertThat(props.realWorldMarkers()).contains("birthday:", "Original airdate");
    assertThat(props.skip()).contains("Trekkie");
    assertThat(props.warmUp()).isFalse();
  }
}
