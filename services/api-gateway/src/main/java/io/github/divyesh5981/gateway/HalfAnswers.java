package io.github.divyesh5981.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

/** Cleans up when a service dies in the middle of its answer, before the error is written. */
@Component
class HalfAnswers implements HandlerExceptionResolver, Ordered {

  @Override
  public ModelAndView resolveException(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler,
      Exception exception) {
    if (exception instanceof IOException broken) {
      if (response.isCommitted()) {
        // Only a broken connection can still tell the client that the answer is not complete.
        throw new UncheckedIOException(broken);
      }
      // The headers describe the answer that never came. Its length would not fit our error.
      response.reset();
    }
    return null;
  }

  @Override
  public int getOrder() {
    return HIGHEST_PRECEDENCE;
  }
}
