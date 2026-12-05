# AGENTS.md

Guidance for AI coding agents working in **JDelayer** (`io.github.nullumie.jdelayer`).

## Build, format, and test

Use the Maven Wrapper: `./mvnw` on Unix/macOS or `.\mvnw.cmd` in Windows PowerShell. The default `feature` profile skips tests and Spotless; use the `integration` profile for compile/test commands to enable both. The profile also disables publishing skips, but the commands below stop before publishing goals, so do not use it casually with publishing commands such as `deploy`:

- Compile main and test sources: `./mvnw test-compile -Pintegration`
- Run the full test suite: `./mvnw test -Pintegration`
- Run one test class: `./mvnw test -Pintegration -Dtest=ClassNameTest`
- Format Java and apply license headers: `./mvnw spotless:apply -Dspotless.skip=false`
- Check formatting and license headers: `./mvnw spotless:check -Dspotless.skip=false`
- Validate and generate Javadocs: `./mvnw javadoc:javadoc`

Replace `./mvnw` with `.\mvnw.cmd` in these commands on Windows PowerShell.

## Project conventions

- **Java and dependencies:** Target Java 21 (`maven.compiler.release=21`). Keep runtime dependencies at zero; `org.jspecify:jspecify:1.0.1` is `provided` scope.
- **Formatting and license:** Spotless applies Google Java Format in AOSP style, import ordering, unused-import removal, and the LGPL-3.0-only header in `licenses/lgpl3-only-header.txt`. Before completing Java changes, run `spotless:apply` with `-Dspotless.skip=false`.
- **Nullability:** Follow JSpecify conventions, including `org.jspecify.annotations.Nullable`, and validate public non-null inputs with `Objects.requireNonNull(...)`.
- **API and documentation:** Make concrete implementation classes `final` and keep complete Javadocs on public and protected APIs. The Maven Javadoc plugin runs during `package`.
- **Generated files:** The flatten plugin creates `.flattened-pom.xml` during the build and removes it during `clean`; use `clean` if that generated file needs removal.

## Concurrency and lifecycle invariants

Preserve these rules when changing the delayer implementation:

1. **Thread confinement (`AbstractDelayer`):** `delay(...)` and `reset()` must run on the bound thread and throw `WrongThreadException` otherwise. `cancel()` and `isDelaying()`, `isCanceled()`, and `isInterrupted()` must remain lock-free and safe from any thread.
2. **Non-interrupting cancellation:** `cancel()` must wake a parked thread with `LockSupport.unpark(thread)`, never `Thread.interrupt()`, and must not change its interrupt status.
3. **Sticky states and interrupt preservation:** `CANCELED` and `INTERRUPTED` remain terminal until `reset()` on the bound thread. An external interrupt must remain set when `delay(...)` throws `InterruptedDelayException`; only `reset()` may clear it, using `Thread.interrupted()`. If `onDelay(long)` catches `InterruptedException`, it must restore the interrupt flag before returning.
4. **Reentrancy and immediate returns:** Re-entrant `delay(...)` while `State.DELAYING` must throw `IllegalStateException`. Even for `duration <= 0` or `deadline <= System.nanoTime()`, check thread confinement and sticky `CANCELED`/`INTERRUPTED` states before returning.
5. **Service registry (`AbstractDelayerService`):** Provision `Delayer` instances lazily from `delay(...)` and expunge dead threads (`!thread.isAlive()`) during provisioning. Do not call registry-mutating methods inside `onProvideDelayer(Thread)`, which runs inside `ConcurrentHashMap.computeIfAbsent`. After `close()`, every operation except `isClosed()` and `close()` must throw `IllegalStateException`.

## Test conventions

Tests use JUnit 6 and the JUnit Platform Suite:

- Place package-private test classes in `io.github.nullumie.jdelayer.test`.
- Surefire runs only `**/DelayerTestSuite.java`; register every new `*Test.java` class in its `@SelectClasses` list for suite runs.
- Group related tests with `@Nested` and `@DisplayName`.
- Name test methods `subject_condition_expectedOutcome`, for example `boundMethods_fromWrongThread_throwWrongThreadException`.
- Use `@ParameterizedTest`, `Named<...>`, and `MethodSource` for multi-overload matrices.
- Coordinate multithreaded tests with `CountDownLatch` and `thread.join(timeout)`, not arbitrary `Thread.sleep` calls. Clean up interrupt flags in `finally` blocks.

## Maintenance

Before finishing, review the following and update as applicable:

- **Agent usage guide:** Keep `docs/llm/usage.txt` synchronized with the library's actual public API, implementation behavior, and recommended usage. Whenever a change affects how the library is used, review and update the guide; verify every API name, behavior, and example against the source and tests, and do not document unsupported or assumed behavior.
- **Javadocs** on any modified public or protected APIs (including `@param`, `@return`, `@throws`, `@see`, and thread-safety or state-transition guarantees). Run `./mvnw javadoc:javadoc` when API signatures, exceptions, or documented behaviors change to ensure Javadocs build cleanly without warnings or broken links.
- **`llms.txt`:** Keep this compact reference accurate and complete. Review and update it whenever a code, documentation, or project-metadata change makes any information it contains inaccurate, incomplete, or out of date. This includes (but is not limited to) public or protected APIs, documented behavior and implementation characteristics, usage guidance, project metadata, and links. Verify claims against the source and tests; do not turn this file into an exhaustive API catalog.
- **`README.md`:** Review and update it whenever a change makes its user-facing information inaccurate or incomplete, including affected API descriptions, installation metadata, behavior, examples, or links.

Match the existing format and style of all documentation files. Edit `AGENTS.md` only when the task explicitly requests a change to this guide; if a task changes build commands, test conventions, dependency versions, or architecture invariants documented here, list the needed `AGENTS.md` updates in your final summary.