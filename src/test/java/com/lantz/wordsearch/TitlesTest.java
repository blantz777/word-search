package com.lantz.wordsearch;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TitlesTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "memory-alpha/Spock.md | Spock | SPOCK",
        "memory-alpha/Deanna Troi.md | Deanna Troi | DEANNATROI",
        "memory-alpha/James T. Kirk.md | James T. Kirk | JAMESTKIRK",
        "memory-alpha/Jem'Hadar.md | Jem'Hadar | JEMHADAR",
        "memory-alpha/Qo'noS.md | Qo'noS | QONOS",
        "wookieepedia/Luke Skywalker_Legends.md | Luke Skywalker | LUKESKYWALKER",
        "wookieepedia/Qui-Gon Jinn.md | Qui-Gon Jinn | QUIGONJINN",
        "wookieepedia/Padmé Amidala.md | Padmé Amidala | PADMEAMIDALA",
        "marvel-database/Peter Parker (Earth-616).md | Peter Parker | PETERPARKER",
        "marvel-database/Venom (Symbiote) (Earth-616).md | Venom | VENOM",
        "arrowverse/arrow.fandom.com/wiki/Oliver_Queen.html | Oliver Queen | OLIVERQUEEN",
        "arrowverse/arrow.fandom.com/wiki/Multiverse#Post-Crisis.html | Multiverse | MULTIVERSE",
        "Worf | Worf | WORF",
      })
  void aTitleBecomesAWord(final String path, final String label, final String letters) {
    assertThat(Titles.word(path)).contains(new Word(label, letters));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "memory-alpha/Caretaker (episode).md",
        "memory-alpha/Accession (TDF) (podcast).md",
        "memory-alpha/Star Trek_ The Motion Picture.md",
        "memory-alpha/Star Trek birthdays.md",
        "memory-alpha/Unnamed Vulcans.md",
        "memory-alpha/8 April.md",
        "memory-alpha/Rom.md",
        "memory-alpha/Depicting Klingons.md",
        "wookieepedia/Timeline of galactic history.md",
        "wookieepedia/List of Star Wars media.md",
        "wookieepedia/Leia Skywalker Organa Solo.md",
        "wookieepedia/R2-D2_Legends.md",
        "marvel-database/Character Index_M.md",
        "marvel-database/National Socialist Party.md",
        "arrowverse/arrow.fandom.com/wiki/Lex_Luthor93d2-2.html",
        "x/#Borg.md",
        "x/ Mick_Rory.md",
        "x/Ezra Bridger_Canon.md",
        "x/_Kanan Jarrus.md",
        "x/Aa Bb Cc Dd.md",
      })
  void aTitleThatMakesNoGoodWordIsLeftOut(final String path) {
    assertThat(Titles.word(path)).isEmpty();
  }

  @Test
  void theLongestAndShortestWordsKept() {
    assertThat(Titles.word("x/Abcdefg Hijklmn.md")).isPresent();
    assertThat(Titles.word("x/Abcdefg Hijklmno.md")).isEmpty();
    assertThat(Titles.word("x/Borg.md")).isPresent();
    assertThat(Titles.word("x/One Two Three.md")).isPresent();
    assertThat(Titles.word("x/One Two Three Four.md")).isEmpty();
  }
}
