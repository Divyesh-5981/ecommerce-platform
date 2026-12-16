package io.github.divyesh5981.payment.provider;

/** The two clear answers. Everything else is a {@link NoClearAnswerException}. */
public sealed interface ChargeResult {

  record Paid(String reference) implements ChargeResult {}

  record Refused() implements ChargeResult {}
}
