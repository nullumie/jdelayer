# JUnit Jupiter Test Guide (`src/test/java`)

Use this guide alongside `SKILL.md` when writing, updating, refactoring, or auditing JUnit Jupiter tests under `src/test/java`.

## 1. Non-Negotiable Test Conventions
* **Package Placement:** Place test classes under `<root-package>.test`, mirroring the production subpackage hierarchy (e.g., `com.example.core.Foo` -> `com.example.test.core.FooTest`).
* **Visibility & Modifiers:**
  * Declare top-level `*Test` classes `public final class <Target>Test` when placed in subpackages so root suites can import them (never mark test classes `abstract`).
  * Keep `@Nested` inner classes default visibility and non-`static` (JUnit silently skips `private` or `static` `@Nested` classes).
  * Keep `@Test`, `@ParameterizedTest`, `@BeforeEach`, `@AfterEach`, and `@MethodSource` methods default visibility (no access modifier).
  * Follow `references/style-and-conventions.md` rules for code cleanliness (no `final` on local variables/parameters, clean guard assertions, and conditional Spotless formatting via `mvn spotless:apply` or `./gradlew spotlessApply`).
* **Class Hierarchy Coverage:**
  * Write a dedicated, runnable `*Test.java` class for **every** concrete and `abstract` production class (testing `abstract` classes via a minimal `private static final` stub inside the test class).
  * Exclude `module-info.java`, `package-info.java`, pure `interface` types without `default`/`static` methods, and trivial exceptions/enums without custom behavior.
* **No Duplicate Inheritance Tests:** Test shared base behavior once in the `abstract` class's `*Test.java`. Concrete subclass `*Test.java` files must cover only overridden methods, `on<Event>(...)` hook behavior, or subclass-specific edge cases.
* **Suite Registration (Maven & Gradle):**
  * Inspect `pom.xml` (`maven-surefire-plugin` `<includes>`) or `build.gradle(.kts)` (`test { include ... }` / JUnit Platform `@Suite` class) to check whether tests run via an explicit `@SelectClasses` suite or `@SelectPackages` / automatic discovery.
  * Whenever a `@SelectClasses` root suite is used and you create a new `*Test.java` class, import it and add `<NewClass>Test.class` to `@SelectClasses` (sorted alphabetically), or the test runner will silently skip it.
* **Organization & Naming:**
  * Group related scenarios with `@Nested` inner classes and descriptive `@DisplayName` annotations.
  * Name test methods strictly using `subject_condition_expectedOutcome` (e.g., `sync_whenInterrupted_cleansUpAndThrows`).
* **Parameterized Tests:** Use `@ParameterizedTest`, `Named.of(...)`, and `@MethodSource` for multi-overload or input matrices. Place `static` source methods inside the `@Nested` class that uses them (or reference `OuterTest#sourceMethod` explicitly).
* **Deterministic Concurrency:**
  * Coordinate multithreaded tests with `CountDownLatch` and `thread.join(timeout)`—never `Thread.sleep`.
  * Always clear or restore thread interrupt flags (`Thread.interrupted()` or `Thread.currentThread().interrupt()`) inside `finally` blocks so leaked interrupts do not poison subsequent tests.

## 2. Execution Workflows

### A. Write / Update Workflow
1. **Inspect Production Hierarchy & Existing Tests:**
   * Read the target production `.java` file(s) and any `abstract` superclass(es).
   * Check `src/test/java/<root-package>/test/...` for existing `*Test.java` files covering the class or its `abstract` base class so shared contract tests are not duplicated.
   * Check `pom.xml` or `build.gradle(.kts)` for a JUnit Platform `@Suite` class.
2. **Design & Write the Test Class:**
   * Follow the **Test Class Skeleton** below.
   * For `abstract` production classes, declare a minimal `private static final` stub inside `*Test.java` and test all shared base behavior there.
   * For concrete subclasses, test only overridden methods, `on<Event>(...)` implementations, and subclass-specific edge cases.
3. **Register in Suite & Format:**
   * Add `<NewClass>Test.class` to `@SelectClasses` (sorted alphabetically) if the project uses an explicit suite class.
   * Run Spotless (`mvn spotless:apply` or `./gradlew spotlessApply`) if `<uses_spotless>` is true.
4. **Verify Execution:**
   * Run `mvn test` (or `mvn test -pl <module>`) / `./gradlew test` (or `./gradlew :<module>:test`) and confirm compilation passes, assertions pass, and the new/updated test class actually executed in the test report.

### B. Audit Workflow (Read-Only Unless Asked to Auto-Fix)
1. **Suite Registration (`UNREGISTERED_TEST`):** Compare all `*Test.java` files under `src/test/java` against `@SelectClasses` if an explicit suite class is configured.
2. **Hierarchy & Placement (`MISSING_TEST` / `ABSTRACT_TEST`):** Verify every applicable concrete and `abstract` production class has a corresponding `public final` runnable `*Test.java` under `<root-package>.test`.
3. **`@Nested` Structure & Modifiers (`UNANNOTATED_NESTED`, `INVALID_NESTED_MODIFIER`, `MISSING_DISPLAY_NAME`, `FLAT_TEST_CLASS`):** Flag inner test classes missing `@Nested` or declared `private`/`static`, missing `@DisplayName` annotations, or multi-scenario flat test classes.
4. **Concurrency, Naming & Visibility (`FLAKY_SLEEP`, `LEAKED_INTERRUPT`, `NAMING_VIOLATION`, `VISIBILITY_VIOLATION`):** Flag `Thread.sleep(...)`, missing `finally` interrupt cleanup, method names not matching `subject_condition_expectedOutcome`, or `public` test/lifecycle methods.
5. **Report or Repair:** Emit `PASS: All tests comply with JUnit Jupiter conventions.` if clean; otherwise group findings by category (and auto-fix if requested).

## 3. Reference Test Class Skeleton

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
    public final class TargetClassTest {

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
                return Stream.of(Arguments.of(Named.of("null input", null)));
            }

            @Test
            void operationName_whenInterruptedOnWorkerThread_cleansUpAndThrows()
                    throws Exception {
                CountDownLatch started = new CountDownLatch(1);
                Thread worker =
                        new Thread(
                                () -> {
                                    try {
                                        started.countDown();
                                        // Execute blocking/interruptible operation
                                    } finally {
                                        Thread.interrupted(); // Clear interrupt flag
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
