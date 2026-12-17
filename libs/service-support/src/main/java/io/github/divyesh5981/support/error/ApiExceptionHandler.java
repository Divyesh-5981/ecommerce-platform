package io.github.divyesh5981.support.error;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
  private static final String CODE = "code";
  private static final String TRACE_ID = "traceId";

  private final List<OutageDetector> outageDetectors;

  ApiExceptionHandler(List<OutageDetector> outageDetectors) {
    this.outageDetectors = outageDetectors;
  }

  @ExceptionHandler
  ProblemDetail handleExpected(ApiException exception) {
    return problem(exception.code(), exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail handleConcurrentUpdate(OptimisticLockingFailureException exception) {
    log.info("Refused a concurrent update: {}", exception.getMessage());
    return problem(
        CommonErrorCode.CONCURRENT_UPDATE,
        "Someone else changed this first. Reload it and try again");
  }

  @ExceptionHandler
  ProblemDetail handleNotLoggedIn(AuthenticationException exception) {
    return problem(
        CommonErrorCode.NOT_LOGGED_IN, "Log in first. The token is missing, expired or not valid");
  }

  @ExceptionHandler
  ProblemDetail handleNotAllowed(AccessDeniedException exception) {
    return problem(CommonErrorCode.NOT_ALLOWED, "You may not do this");
  }

  @ExceptionHandler(AuthenticationServiceException.class)
  ProblemDetail handleOutage(Exception exception) {
    log.error("A system we depend on is unavailable or too slow", exception);
    return traceable(
        problem(
            CommonErrorCode.TEMPORARILY_UNAVAILABLE,
            "The service is temporarily unavailable. Try again soon"));
  }

  @ExceptionHandler
  ProblemDetail handleUnexpected(Exception exception) {
    if (outageDetectors.stream().anyMatch(detector -> detector.isOutage(exception))) {
      return handleOutage(exception);
    }
    log.error("Unexpected failure", exception);
    return traceable(problem(CommonErrorCode.INTERNAL_ERROR, "Something went wrong on our side"));
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldProblem> problems =
        exception.getAllErrors().stream()
            .map(error -> fieldProblem(error, error.getObjectName()))
            .toList();
    return validationFailed(exception, problems, headers, request);
  }

  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldProblem> problems =
        exception.getParameterValidationResults().stream()
            .flatMap(result ->
                result.getResolvableErrors().stream()
                    .map(error ->
                        fieldProblem(error, result.getMethodParameter().getParameterName())))
            .toList();
    return validationFailed(exception, problems, headers, request);
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception exception,
      Object body,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ResponseEntity<Object> response =
        super.handleExceptionInternal(exception, body, headers, status, request);
    if (response != null && response.getBody() instanceof ProblemDetail problem) {
      addCodeIfMissing(problem);
    }
    return response;
  }

  private ResponseEntity<Object> validationFailed(
      Exception exception, List<FieldProblem> problems, HttpHeaders headers, WebRequest request) {
    ProblemDetail problem = problem(CommonErrorCode.VALIDATION_FAILED, "Request validation failed");
    problem.setProperty("errors", problems);
    return handleExceptionInternal(
        exception, problem, headers, CommonErrorCode.VALIDATION_FAILED.status(), request);
  }

  /**
   * An error inside a body names its own field. A wrong parameter only has the parameter's name.
   */
  private static FieldProblem fieldProblem(MessageSourceResolvable error, String parameter) {
    return new FieldProblem(
        error instanceof FieldError field ? field.getField() : parameter,
        error.getDefaultMessage());
  }

  private static ProblemDetail problem(ErrorCode code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
    problem.setProperty(CODE, code.name());
    return problem;
  }

  /** With this value, support finds the log lines and the trace of exactly this request. */
  private static ProblemDetail traceable(ProblemDetail problem) {
    String traceId = MDC.get(TRACE_ID);
    if (traceId != null) {
      problem.setProperty(TRACE_ID, traceId);
    }
    return problem;
  }

  private static void addCodeIfMissing(ProblemDetail problem) {
    if (problem.getProperties() == null || !problem.getProperties().containsKey(CODE)) {
      problem.setProperty(CODE, HttpStatus.valueOf(problem.getStatus()).name());
    }
  }
}
