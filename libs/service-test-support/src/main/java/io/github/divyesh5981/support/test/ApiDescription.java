package io.github.divyesh5981.support.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.test.web.servlet.client.RestTestClient;

/** What a service says about its own API. The storefront generates its code from it. */
public record ApiDescription(String json) {

  public static ApiDescription of(RestTestClient client) {
    return new ApiDescription(
        client
            .get()
            .uri("/v3/api-docs")
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(String.class)
            .returnResult()
            .getResponseBody());
  }

  public void expectEveryCodeOf(Class<? extends Enum<?>> errorCodes) {
    List<String> described = JsonPath.read(json, "$.components.schemas.ErrorCode.enum");
    assertThat(described)
        .as("a code without @FailsWith on an endpoint")
        .containsAll(Arrays.stream(errorCodes.getEnumConstants()).map(Enum::name).toList());
  }

  /** Java compares a pattern with the whole text, but JavaScript is happy with a part of it. */
  public void expectPatternsForTheWholeText() {
    List<String> patterns = JsonPath.read(json, "$..[?(@.pattern)].pattern");
    assertThat(patterns).allSatisfy(pattern -> assertThat(pattern).startsWith("^").endsWith("$"));
  }

  public List<String> answersOf(String method, String path) {
    return List.copyOf(
        JsonPath.<Map<String, Object>>read(
                json, "$.paths['%s'].%s.responses".formatted(path, method))
            .keySet());
  }

  public List<String> requiredPartsOf(String schema) {
    return JsonPath.read(json, "$.components.schemas.%s.required".formatted(schema));
  }

  public <T> T read(String path) {
    return JsonPath.read(json, path);
  }
}
