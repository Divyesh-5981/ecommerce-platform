package io.github.divyesh5981.support.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Run these on production and test classes. */
public final class TimingRules {

  @ArchTest
  public static final ArchRule nothingSleeps =
      noClasses()
          .should()
          .callMethod(Thread.class, "sleep", long.class)
          .orShould()
          .callMethod(Thread.class, "sleep", java.time.Duration.class)
          .because("a fixed delay hides a timing bug, so wait for a condition instead");

  private TimingRules() {}
}
