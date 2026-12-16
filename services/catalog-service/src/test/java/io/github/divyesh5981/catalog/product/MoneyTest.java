package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

  @ParameterizedTest
  @CsvSource({"5, USD, 5.00", "19.9900, USD, 19.99", "500, JPY, 500", "1.5, KWD, 1.500"})
  void usesTheDecimalPlacesOfTheCurrency(BigDecimal amount, String currency, String expected) {
    assertThat(money(amount, currency).amount()).hasToString(expected);
  }

  @ParameterizedTest
  @CsvSource({"19.999, USD", "10.5, JPY"})
  void refusesToRoundSilently(BigDecimal amount, String currency) {
    assertThatIllegalArgumentException().isThrownBy(() -> money(amount, currency));
  }

  @Test
  void treatsTheSameValueAsEqual() {
    assertThat(money(new BigDecimal("5"), "USD")).isEqualTo(money(new BigDecimal("5.00"), "USD"));
  }

  private static Money money(BigDecimal amount, String currency) {
    return new Money(amount, Currency.getInstance(currency));
  }
}
