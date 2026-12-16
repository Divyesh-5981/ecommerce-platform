package io.github.divyesh5981.order.order;

import org.springframework.security.oauth2.jwt.Jwt;

/** Taken from the login and never from the request, or we could be used to email strangers. */
final class ContactEmail {

  private ContactEmail() {}

  static String of(Jwt login) {
    String email = login.getClaimAsString("email");
    if (email == null || !Boolean.TRUE.equals(login.getClaimAsBoolean("email_verified"))) {
      throw OrderRefusedException.emailNotVerified();
    }
    return email;
  }
}
