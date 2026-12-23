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

import org.junit.jupiter.api.Test;

class LevelTest {

  @Test
  void aLevelIsFoundByItsId() {
    assertThat(Level.of("easy")).contains(Level.EASY);
    assertThat(Level.of("hard")).contains(Level.HARD);
    assertThat(Level.of("EASY")).isEmpty();
    assertThat(Level.of(null)).isEmpty();
  }

  @Test
  void harderLevelsAreBiggerAndRunMoreWays() {
    assertThat(Level.EASY.ways()).isDeepEqualTo(new int[][] {{0, 1}, {1, 0}});
    assertThat(Level.MEDIUM.ways()).hasNumberOfRows(8);
    assertThat(Level.HARD.ways()).hasNumberOfRows(8);
    assertThat(Level.EASY.wordFill()).isFalse();
    assertThat(Level.MEDIUM.wordFill()).isTrue();
    assertThat(Level.HARD.wordFill()).isTrue();
    assertThat(Level.EASY.decoys()).isZero();
    assertThat(Level.MEDIUM.decoys()).isZero();
    assertThat(Level.HARD.decoys()).isEqualTo(8);
    assertThat(Level.EASY.size()).isLessThan(Level.MEDIUM.size());
    assertThat(Level.MEDIUM.words()).isLessThan(Level.HARD.words());
    assertThat(Level.EASY.pool()).isLessThan(Level.HARD.pool());
    assertThat(Level.MEDIUM.label()).isEqualTo("Medium");
    assertThat(Level.MEDIUM.hint()).isEqualTo("Every direction, backwards too");
  }
}
