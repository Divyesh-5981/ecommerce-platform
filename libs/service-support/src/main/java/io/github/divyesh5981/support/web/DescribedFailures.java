package io.github.divyesh5981.support.web;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import io.github.divyesh5981.support.error.ErrorCode;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.web.method.HandlerMethod;

/** Adds the error answers to the description of every endpoint. */
class DescribedFailures implements OperationCustomizer, OpenApiCustomizer {

  static final String PROBLEM = "Problem";
  static final String ERROR_CODE = "ErrorCode";

  private static final String CODES = "x-error-codes";
  private static final String BAD_REQUEST = "400";

  // The names without an enum of ours come from the gateway or from HTTP itself.
  private static final List<String> WRONG_INPUT = List.of("VALIDATION_FAILED", "BAD_REQUEST");
  private static final List<String> POSSIBLE_EVERYWHERE =
      List.of(
          "NOT_LOGGED_IN",
          "NOT_ALLOWED",
          "CONCURRENT_UPDATE",
          "TOO_MANY_REQUESTS",
          "TEMPORARILY_UNAVAILABLE",
          "INTERNAL_ERROR",
          "NOT_FOUND",
          "METHOD_NOT_ALLOWED",
          "NOT_ACCEPTABLE",
          "UNSUPPORTED_MEDIA_TYPE");

  @Override
  public Operation customize(Operation operation, HandlerMethod method) {
    Map<String, List<String>> codesByStatus = new TreeMap<>();
    if (operation.getParameters() != null || operation.getRequestBody() != null) {
      codesByStatus.put(BAD_REQUEST, new ArrayList<>(WRONG_INPUT));
    }
    failuresOf(method)
        .forEach((status, codes) ->
            codesByStatus.computeIfAbsent(status, _ -> new ArrayList<>()).addAll(codes));

    ApiResponses responses = operation.getResponses();
    codesByStatus.forEach((status, codes) -> responses.addApiResponse(status, answer(codes)));
    responses.setDefault(answer(POSSIBLE_EVERYWHERE));
    return operation;
  }

  /** Runs when all operations are described, so it knows every code that this service names. */
  @Override
  public void customise(OpenAPI description) {
    var codes = new TreeSet<String>();
    description.getPaths().values().stream()
        .flatMap(path -> path.readOperations().stream())
        .flatMap(operation -> operation.getResponses().values().stream())
        .filter(answer -> answer.getExtensions() != null)
        .map(answer -> (Collection<?>) answer.getExtensions().get(CODES))
        .forEach(names -> names.forEach(name -> codes.add(name.toString())));

    var code = new StringSchema();
    codes.forEach(code::addEnumItem);
    description.getComponents().addSchemas(ERROR_CODE, code).addSchemas(PROBLEM, problem());
  }

  private static Map<String, List<String>> failuresOf(HandlerMethod method) {
    return Arrays.stream(method.getMethod().getAnnotations())
        .filter(annotation ->
            AnnotatedElementUtils.isAnnotated(annotation.annotationType(), DescribesFailures.class))
        .flatMap(annotation -> Arrays.stream((ErrorCode[]) AnnotationUtils.getValue(annotation)))
        .collect(
            groupingBy(
                code -> Integer.toString(code.status().value()),
                mapping(ErrorCode::name, toList())));
  }

  private static ApiResponse answer(List<String> codes) {
    var body = new MediaType().schema(new Schema<>().$ref(PROBLEM));
    var answer =
        new ApiResponse()
            .description(String.join(", ", codes))
            .content(
                new Content()
                    .addMediaType(
                        org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE, body));
    answer.addExtension(CODES, List.copyOf(codes));
    return answer;
  }

  private static Schema<?> problem() {
    var fieldProblem =
        object()
            .addProperty("field", new StringSchema())
            .addProperty("message", new StringSchema())
            .required(List.of("field", "message"));
    return object()
        .description("RFC 9457, with a code that does not change")
        .addProperty("title", new StringSchema())
        .addProperty("status", schema("integer"))
        .addProperty("detail", new StringSchema())
        .addProperty("instance", new StringSchema())
        .addProperty("code", new Schema<>().$ref(ERROR_CODE))
        .addProperty("traceId", new StringSchema().description("Only for failures on our side"))
        .addProperty(
            "errors",
            schema("array").items(fieldProblem).description("Only with VALIDATION_FAILED"))
        .required(List.of("status", "code"));
  }

  private static Schema<?> object() {
    return schema("object");
  }

  private static Schema<?> schema(String type) {
    return new Schema<>().types(Set.of(type));
  }
}
