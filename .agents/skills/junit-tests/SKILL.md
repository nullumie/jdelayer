---
name: junit-tests
description: Write, update, refactor, or audit JUnit Jupiter tests following this Maven project's test suite architecture, naming, hierarchy coverage, and concurrency conventions. Trigger whenever creating, editing, or reviewing test files under src/test/java.
---

# JUnit Jupiter Test Conventions

Maintain clean, deterministic, properly registered JUnit Jupiter tests under `src/test/java` that follow this project's hierarchy and suite conventions.

## Non-Negotiable Rules
* **Package Placement:** Place test classes under `<root-package>.test`, mirroring the production subpackage hierarchy (e.g., `com.example.core.Foo` -> `com.example.test.core.FooTest`).
* **Visibility:**
  * Declare top-level `*Test` classes `public` when placed in subpackages so the root suite can import them.
  * Keep `@Nested` inner classes package-private and non-`static` (JUnit silently skips `private` or `static` `@Nested` classes).
  * Keep `@Test`, `@ParameterizedTest`, `@BeforeEach`, `@AfterEach`, and `@MethodSource` methods package-private.
* **Class Hierarchy Coverage:**
  * Write a dedicated, runnable `*Test.java` class for **every** concrete and `abstract` production class (testing `abstract` classes via a minimal concrete stub). Never mark test classes `abstract`.
  * Exclude `module-info.java`, `package-info.java`, pure `interface` types without `default`/`static` methods, and trivial exceptions/enums without custom behavior.
* **No Duplicate Inheritance Tests:** Test shared base behavior once in the `abstract` class's `*Test.java`. Subclass `*Test.java` files must cover only overridden methods, subclass-specific behavior, or new edge cases.
* **Suite Registration:** Maven Surefire executes only the suite configured in `pom.xml` (`<includes>`). Whenever you create a new `*Test.java` class, import and add it to the suite's `@SelectClasses` list (unless the suite uses `@SelectPackages`), or Surefire will silently skip it.
* **Organization & Naming:**
  * Group related scenarios with `@Nested` inner classes and descriptive `@DisplayName` annotations.
  * Name test methods strictly using `subject_condition_expectedOutcome` (e.g., `delay_whenInterrupted_throwsInterruptedDelayException`).
* **Parameterized Tests:** Use `@ParameterizedTest`, `Named.of(...)`, and `@MethodSource` for multi-overload or input matrices. Place `static` source methods inside the `@Nested` class that uses them (or reference `OuterTest#sourceMethod` explicitly).
* **Deterministic Concurrency:**
  * Coordinate multithreaded tests with `CountDownLatch` and `thread.join(timeout)`—never `Thread.sleep`.
  * Always clear or restore thread interrupt flags (`Thread.interrupted()` or `Thread.currentThread().interrupt()`) inside `finally` blocks so leaked interrupts do not poison subsequent tests.

---

## Execution Modes

Select the workflow below based on the user's request:
* **Write / Update Mode:** User asks to add or modify tests for a class, feature, or bug fix -> Run **Write Workflow**.
* **Audit Mode:** User asks to audit, review, or check existing tests for convention violations or missing suite registrations -> Run **Audit Workflow** (read-only report unless asked to auto-fix).

---

### Write Workflow (Creating or Updating Tests)

1. **Inspect Production Hierarchy & Existing Tests:**
   * Read the target production `.java` file(s) and any superclass(es).
   * Check `src/test/java/<root-package>/test/...` for existing `*Test.java` files covering the class or its `abstract` base class so shared contract tests are not duplicated.
   * Inspect `pom.xml` (`maven-surefire-plugin` `<includes>`) to locate the root JUnit Platform Suite class.
2. **Design & Write the Test Class:**
   * Follow the **Test Class Skeleton** below.
   * For `abstract` production classes, declare a minimal `private static final` stub inside the `*Test.java` class and test all shared base behavior there.
   * For concrete subclasses, test only overridden methods, subclass-specific behavior, and subclass-specific edge cases.
   * Use `CountDownLatch` + `thread.join(timeout)` for concurrency tests and clean up interrupt status in `finally`.
3. **Register in Test Suite:**
   * If a new `*Test.java` class was created, import it in the root suite class and add `<NewClass>Test.class` to `@SelectClasses` (keep entries sorted alphabetically).
4. **Verify Execution:**
   * Run `mvn test` (or `mvn test -pl <module>` in multi-module repos) and verify that:
     * Compilation and all assertions pass.
     * The new or updated test class actually executed in Surefire's run output (confirming it was not skipped due to missing suite registration or `private`/`static` `@Nested` modifiers).

---

### Audit Workflow (Read-Only Convention Check)

1. **Check Suite Registration:**
   * Locate the root suite class from `pom.xml` (`maven-surefire-plugin` `<includes>`).
   * Compare all `*Test.java` files under `src/test/java` against the classes listed in `@SelectClasses` (if `@SelectPackages` is not used). Flag any unregistered test classes (`UNREGISTERED_TEST`).
2. **Check Hierarchy & Placement:**
   * Verify every applicable production class (including `abstract` classes) has a corresponding `public` runnable `*Test.java` under `<root-package>.test` (`MISSING_TEST` / `ABSTRACT_TEST`).
3. **Check `@Nested` Structure & Modifiers:**
   * Flag inner classes containing `@Test` or `@ParameterizedTest` methods that lack `@Nested` (`UNANNOTATED_NESTED` — silently ignored by JUnit).
   * Flag `@Nested` classes declared `private` or `static` (`INVALID_NESTED_MODIFIER` — silently skipped by JUnit).
   * Flag `@Nested` or top-level `*Test` classes missing `@DisplayName` (`MISSING_DISPLAY_NAME`).
   * Flag test classes with multiple scenarios placed directly at the top level instead of grouped under `@Nested` classes (`FLAT_TEST_CLASS`).
4. **Scan for Concurrency, Naming & Visibility Violations:**
   * Flag `Thread.sleep(...)` calls in tests (`FLAKY_SLEEP`).
   * Flag interrupt tests missing `finally` cleanup (`LEAKED_INTERRUPT`).
   * Flag test method names not matching `subject_condition_expectedOutcome` (`NAMING_VIOLATION`).
   * Flag `public` test/lifecycle methods that should be package-private (`VISIBILITY_VIOLATION`).
5. **Emit Report:**
   * Group findings by category (`UNREGISTERED_TEST`, `MISSING_TEST`, `ABSTRACT_TEST`, `UNANNOTATED_NESTED`, `INVALID_NESTED_MODIFIER`, `MISSING_DISPLAY_NAME`, `FLAT_TEST_CLASS`, `FLAKY_SLEEP`, `LEAKED_INTERRUPT`, `NAMING_VIOLATION`, `VISIBILITY_VIOLATION`).
   * If zero issues are found, report `PASS: All tests comply with JUnit Jupiter conventions.`
   * Otherwise, offer to fix the flagged issues.

---

## Reference Skeleton

### Standard & Abstract Base Test Skeleton
```java
package com.example.test.subpackage;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("TargetClass")
public class TargetClassTest {

    // Minimal concrete stub when TargetClass is abstract:
    // private static final class StubTargetClass extends TargetClass { ... }

    @Nested
    @DisplayName("operationName")
    class OperationName {

        @Test
        void operationName_whenValidInput_returnsExpectedResult() {
            // Arrange, Act, Assert
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("invalidInputs")
        void operationName_whenInvalidInput_throwsIllegalArgumentException(Object input) {
            // AssertThrows
        }

        static Stream<Arguments> invalidInputs() {
            return Stream.of(
                Arguments.of(Named.of("null input", null))
            );
        }

        @Test
        void operationName_whenInterruptedOnWorkerThread_cleansUpAndThrows() throws Exception {
            CountDownLatch started = new CountDownLatch(1);
            Thread worker = new Thread(() -> {
                try {
                    started.countDown();
                    // Execute blocking/interruptible operation
                } finally {
                    Thread.interrupted(); // Clear interrupt flag before thread exit
                }
            });

            worker.start();
            assertTrue(started.await(1, TimeUnit.SECONDS));
            worker.interrupt();
            worker.join(1000);
            assertFalse(worker.isAlive());
        }
    }
}
```
