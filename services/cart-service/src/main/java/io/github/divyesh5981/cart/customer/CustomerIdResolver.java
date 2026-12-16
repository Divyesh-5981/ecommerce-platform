package io.github.divyesh5981.cart.customer;

import java.util.regex.Pattern;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;

/**
 * LEARNING SHORTCUT: trusts a header, so anyone can act as any customer. Phase 3 replaces this with
 * the customer from the login token.
 */
class CustomerIdResolver implements HandlerMethodArgumentResolver {

  private static final String HEADER = "X-Customer-Id";
  private static final Pattern SAFE_AS_REDIS_KEY = Pattern.compile("[A-Za-z0-9-]{1,64}");

  @Override
  public boolean supportsParameter(MethodParameter parameter) {
    return parameter.getParameterType() == CustomerId.class;
  }

  @Override
  public CustomerId resolveArgument(
      MethodParameter parameter,
      ModelAndViewContainer container,
      NativeWebRequest request,
      WebDataBinderFactory binders)
      throws MissingRequestHeaderException {
    String value = request.getHeader(HEADER);
    if (value == null) {
      throw new MissingRequestHeaderException(HEADER, parameter);
    }
    if (!SAFE_AS_REDIS_KEY.matcher(value).matches()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, HEADER + " is not a valid id");
    }
    return new CustomerId(value);
  }
}
