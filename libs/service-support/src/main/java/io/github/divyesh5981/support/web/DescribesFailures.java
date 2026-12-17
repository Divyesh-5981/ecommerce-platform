package io.github.divyesh5981.support.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks the annotation with which a service lists the error codes of an endpoint. Each service has
 * its own, because an annotation can only name the values of one enum.
 */
@Target(ElementType.ANNOTATION_TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface DescribesFailures {}
