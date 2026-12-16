package io.github.divyesh5981.support.error;

/**
 * Recognises failures that mean "a system we depend on is down" when the type alone cannot tell.
 */
@FunctionalInterface
public interface OutageDetector {

  boolean isOutage(Exception exception);
}
