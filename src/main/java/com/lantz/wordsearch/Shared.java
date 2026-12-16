package com.lantz.wordsearch;

import com.lantz.appcommons.Library;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** What this app takes from app-commons, made with its own settings. */
@Configuration
public class Shared {

  /** The articles the words come from: Qdrant, read over REST. */
  @Bean
  public Library library(final WordSearchProperties props) {
    return new Library(
        props.qdrantUrl(),
        props.qdrantApiKey(),
        props.collection(),
        Duration.ofSeconds(props.timeoutSeconds()));
  }
}
