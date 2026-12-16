package io.github.divyesh5981.support.security;

import java.security.Principal;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** The customer is whoever the token names. Nothing else in a request can change that. */
class CustomerIdResolver implements HandlerMethodArgumentResolver {

  @Override
  public boolean supportsParameter(MethodParameter parameter) {
    return parameter.getParameterType() == CustomerId.class;
  }

  @Override
  public CustomerId resolveArgument(
      MethodParameter parameter,
      ModelAndViewContainer container,
      NativeWebRequest request,
      WebDataBinderFactory binders) {
    Principal customer = request.getUserPrincipal();
    if (customer == null) {
      throw new IllegalStateException("This endpoint needs a customer but is open to everyone");
    }
    return new CustomerId(customer.getName());
  }
}
