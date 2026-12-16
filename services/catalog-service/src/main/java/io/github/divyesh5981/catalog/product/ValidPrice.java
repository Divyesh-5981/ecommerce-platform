package io.github.divyesh5981.catalog.product;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The currency exists and the amount has no more decimal places than that currency uses. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidPriceValidator.class)
@interface ValidPrice {

  String message() default "must be a valid price";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
