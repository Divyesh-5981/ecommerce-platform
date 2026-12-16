package io.github.divyesh5981.support.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;

/**
 * How every service is put together. Run these on production classes only. The rules about
 * controllers may find none, because some services only handle messages.
 */
public final class ArchitectureRules {

  @ArchTest
  public static final ArchRule controllersDoNotTouchTheDatabase =
      noClasses()
          .that()
          .areAnnotatedWith(RestController.class)
          .should()
          .dependOnClassesThat()
          .areAssignableTo(Repository.class)
          .because("rules and transactions live in services, so call a service instead")
          .allowEmptyShould(true);

  @ArchTest
  public static final ArchRule controllersDoNotSeeEntities =
      noClasses()
          .that()
          .areAnnotatedWith(RestController.class)
          .should()
          .dependOnClassesThat()
          .areAnnotatedWith(Entity.class)
          .because("a table change must not change the API, so return a response record instead")
          .allowEmptyShould(true);

  @ArchTest
  public static final ArchRule featuresDoNotDependOnEachOtherInCircles =
      slices()
          .matching("io.github.divyesh5981.*.(*)..")
          .should()
          .beFreeOfCycles()
          .because("features that need each other cannot be changed or removed alone");

  private ArchitectureRules() {}
}
