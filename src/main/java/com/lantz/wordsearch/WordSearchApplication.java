package com.lantz.wordsearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/** Word Search: puzzles whose words are the best-known articles of a topic in Qdrant. */
@SpringBootApplication
@EnableConfigurationProperties(WordSearchProperties.class)
// Not a utility class: Spring instantiates (and CGLIB-proxies) it as a @Configuration, so it needs
// a non-private constructor. Same targeted suppression as the other apps in this workspace.
@SuppressWarnings("PMD.UseUtilityClass")
public class WordSearchApplication {

  public static void main(final String[] args) {
    SpringApplication.run(WordSearchApplication.class, args);
  }
}
