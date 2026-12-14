package com.lantz.wordsearch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Asks Qdrant (REST) which articles a source has and how each of them starts. */
@Service
public class QdrantClient {

  private final WordSearchProperties props;
  private final ObjectMapper mapper = new ObjectMapper();
  private final HttpClient http;

  public QdrantClient(final WordSearchProperties props) {
    this.props = props;
    this.http =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
  }

  /**
   * A source's biggest articles: the {@code path}s with the most chunks, biggest first.
   *
   * @param source the {@code source} payload value
   * @param limit how many at most
   * @throws IOException if Qdrant refused, failed or took too long
   * @throws InterruptedException if interrupted while waiting
   */
  public List<String> biggestArticles(final String source, final int limit)
      throws IOException, InterruptedException {
    final ObjectNode body = mapper.createObjectNode().put("key", "path").put("limit", limit);
    body.putObject("filter").putArray("must").add(match("source", "value", source));
    final List<String> paths = new ArrayList<>();
    for (final JsonNode hit : post("/facet", body).path("hits")) {
      paths.add(hit.path("value").asText());
    }
    return paths;
  }

  /**
   * How articles start.
   *
   * @param paths the articles, each by its path in the collection
   * @return each found article's first chunk of text, by its path
   * @throws IOException if Qdrant refused, failed or took too long
   * @throws InterruptedException if interrupted while waiting
   */
  public Map<String, String> firstChunks(final List<String> paths)
      throws IOException, InterruptedException {
    final Map<String, String> chunks = new HashMap<>();
    if (paths.isEmpty()) return chunks;
    final ObjectNode body = mapper.createObjectNode().put("limit", paths.size());
    body.put("with_vector", false).putArray("with_payload").add("path").add("text_segment");
    final ArrayNode any = mapper.createArrayNode();
    paths.forEach(any::add);
    body.putObject("filter")
        .putArray("must")
        .add(match("path", "any", any))
        .add(match("chunk_index", "value", 0));
    for (final JsonNode point : post("/points/scroll", body).path("points")) {
      final JsonNode payload = point.path("payload");
      chunks.put(payload.path("path").asText(), payload.path("text_segment").asText());
    }
    return chunks;
  }

  /** A filter condition: the payload key matches this value ("value") or one of these ("any"). */
  private ObjectNode match(final String key, final String how, final Object wanted) {
    final ObjectNode condition = mapper.createObjectNode().put("key", key);
    condition.putObject("match").set(how, mapper.valueToTree(wanted));
    return condition;
  }

  private JsonNode post(final String path, final ObjectNode body)
      throws IOException, InterruptedException {
    final HttpRequest.Builder request =
        HttpRequest.newBuilder(
                URI.create(props.qdrantUrl() + "/collections/" + props.collection() + path))
            .timeout(Duration.ofSeconds(props.timeoutSeconds()))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
    if (!props.qdrantApiKey().isBlank()) request.header("api-key", props.qdrantApiKey());
    final HttpResponse<String> res =
        http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    if (res.statusCode() != 200) {
      throw new IOException("Qdrant error: HTTP " + res.statusCode());
    }
    return mapper.readTree(res.body()).path("result");
  }
}
