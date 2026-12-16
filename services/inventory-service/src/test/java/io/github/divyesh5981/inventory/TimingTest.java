package io.github.divyesh5981.inventory;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import io.github.divyesh5981.support.test.TimingRules;

@AnalyzeClasses(packagesOf = InventoryApplication.class)
class TimingTest {

  @ArchTest static final ArchTests rules = ArchTests.in(TimingRules.class);
}
