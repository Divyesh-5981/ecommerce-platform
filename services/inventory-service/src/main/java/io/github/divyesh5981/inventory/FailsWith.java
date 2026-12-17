package io.github.divyesh5981.inventory;

import io.github.divyesh5981.support.web.DescribesFailures;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The codes that this endpoint adds to the ones that every endpoint can answer with. */
@DescribesFailures
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FailsWith {

  InventoryErrorCode[] value();
}
