package io.github.divyesh5981.catalog.product;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Currency;
import java.util.Optional;

class ValidPriceValidator implements ConstraintValidator<ValidPrice, PriceRequest> {

  @Override
  public boolean isValid(PriceRequest price, ConstraintValidatorContext context) {
    if (price.amount() == null || price.currency() == null) {
      return true; // @NotNull on the fields reports this
    }
    Optional<Currency> currency = Money.currency(price.currency());
    if (currency.isEmpty()) {
      return reject(context, "currency", "must be an ISO 4217 currency code such as USD");
    }
    if (!Money.fits(price.amount(), currency.get())) {
      return reject(context, "amount", "has too many decimal places for " + price.currency());
    }
    return true;
  }

  private static boolean reject(ConstraintValidatorContext context, String field, String message) {
    context.disableDefaultConstraintViolation();
    context
        .buildConstraintViolationWithTemplate(message)
        .addPropertyNode(field)
        .addConstraintViolation();
    return false;
  }
}
