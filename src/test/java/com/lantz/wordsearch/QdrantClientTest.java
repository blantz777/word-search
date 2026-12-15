package com.lantz.wordsearch;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.lantz.appcommons.testing.TestNet;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QdrantClientTest {

  private static final String FACET = "/collections/documents/facet";
  private static final String SCROLL = "/collections/documents/points/scroll";

  private WireMockServer server;
  private String url;

  @BeforeEach
  void setUp() {
    server = new WireMockServer(options().bindAddress(TestNet.LOOPBACK).dynamicPort());
    server.start();
    url = "http://" + TestNet.LOOPBACK + ":" + server.port();
  }

  @AfterEach
  void tearDown() {
    server.stop();
  }

  @Test
  void asksForASourcesBiggestArticles() throws Exception {
    server.stubFor(
        post(FACET)
            .willReturn(
                okJson(
                    "{\"result\":{\"hits\":[{\"value\":\"memory-alpha/Spock.md\",\"count\":152},"
                        + "{\"value\":\"memory-alpha/Worf.md\",\"count\":144}]},\"status\":\"ok\"}")));

    assertThat(new QdrantClient(Fixtures.props(url, "s3cret")).biggestArticles("memory-alpha", 2))
        .containsExactly("memory-alpha/Spock.md", "memory-alpha/Worf.md");

    server.verify(
        postRequestedFor(urlEqualTo(FACET))
            .withHeader("api-key", equalTo("s3cret"))
            .withHeader("Content-Type", equalTo("application/json"))
            .withRequestBody(
                equalToJson(
                    "{\"key\":\"path\",\"limit\":2,\"filter\":{\"must\":["
                        + "{\"key\":\"source\",\"match\":{\"value\":\"memory-alpha\"}}]}}")));
  }

  @Test
  void asksHowArticlesStart() throws Exception {
    server.stubFor(
        post(SCROLL)
            .willReturn(
                okJson(
                    "{\"result\":{\"points\":[{\"id\":\"a\",\"payload\":{\"path\":\"m/Spock.md\","
                        + "\"text_segment\":\"# Spock\"}}]}}")));

    assertThat(
            new QdrantClient(Fixtures.props(url, " "))
                .firstChunks(List.of("m/Spock.md", "m/Worf.md")))
        .isEqualTo(Map.of("m/Spock.md", "# Spock"));

    server.verify(
        postRequestedFor(urlEqualTo(SCROLL))
            .withoutHeader("api-key")
            .withRequestBody(
                equalToJson(
                    "{\"limit\":2,\"with_vector\":false,\"with_payload\":[\"path\",\"text_segment\"],"
                        + "\"filter\":{\"must\":["
                        + "{\"key\":\"path\",\"match\":{\"any\":[\"m/Spock.md\",\"m/Worf.md\"]}},"
                        + "{\"key\":\"chunk_index\",\"match\":{\"value\":0}}]}}")));
  }

  @Test
  void noArticlesAreNotAskedAbout() throws Exception {
    assertThat(new QdrantClient(Fixtures.props(url, "")).firstChunks(List.of())).isEmpty();
    assertThat(server.getAllServeEvents()).isEmpty();
  }

  @Test
  void aRefusalIsAnError() {
    server.stubFor(post(FACET).willReturn(aResponse().withStatus(403)));
    assertThatThrownBy(() -> new QdrantClient(Fixtures.props(url, "")).biggestArticles("x", 1))
        .isInstanceOf(IOException.class)
        .hasMessage("Qdrant error: HTTP 403");
  }

  @Test
  void anAnswerSlowerThanTheTimeoutIsAnError() {
    server.stubFor(post(FACET).willReturn(okJson("{}").withFixedDelay(4000)));
    assertThatThrownBy(() -> new QdrantClient(Fixtures.props(url, "")).biggestArticles("x", 1))
        .isInstanceOf(IOException.class);
  }
}
