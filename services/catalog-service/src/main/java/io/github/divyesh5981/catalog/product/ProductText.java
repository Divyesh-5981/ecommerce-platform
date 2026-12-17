package io.github.divyesh5981.catalog.product;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Postgres cannot store the NUL character in text, so it is refused before it reaches the database.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Pattern(regexp = "^[^\\x00]*$", message = "must not contain the NUL character")
@interface ProductText {

  String message() default "must be storable text";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
