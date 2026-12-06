# AGENTS.md

Guidance for AI coding agents maintaining **JDelayer** (`io.github.nullumie.jdelayer`).

> **Meta-rule:** Do not edit `AGENTS.md` unless the prompt explicitly asks you to. If a task changes build commands, test rules, dependency versions, or architectural invariants documented here, list the required `AGENTS.md` updates in your final summary instead.

## Repository layout
- `src/main/java/io/github/nullumie/jdelayer/` — Core library public APIs and implementations
- `src/test/java/io/github/nullumie/jdelayer/test/` — Test suite entry point and `*Test.java` test classes
- `docs/llm/usage.txt` — Detailed usage reference guide for external AI agents consuming this library
- `llms.txt` — Concise entry point for external AI agents consuming this library
- `licenses/` — License files and header template enforced by Spotless

## Build, format, and test
Use the Maven Wrapper (`./mvnw` on Unix/macOS; substitute `.\mvnw.cmd` on Windows PowerShell).

The default `feature` profile sets `maven.test.skip=true` and `spotless.skip=true`. Always pass `-Pintegration` when compiling or running tests so test sources are compiled and Spotless is enabled. *(Note: `-Pintegration` also sets `skipPublishing=false`, so never combine it with `deploy`.)*

- **Compile main & tests:** `./mvnw test-compile -Pintegration`
- **Run full test suite:** `./mvnw test -Pintegration`
- **Run single test class:** `./mvnw test -Pintegration -Dtest=ClassNameTest`
- **Format & apply headers:** `./mvnw spotless:apply -Dspotless.skip=false`
- **Check formatting:** `./mvnw spotless:check -Dspotless.skip=false`
- **Validate Javadocs:** `./mvnw javadoc:javadoc`
- **Pre-completion verification:** `./mvnw spotless:apply test javadoc:javadoc -Pintegration`

## Project conventions
- **Java & dependencies:** Match the `<maven.compiler.release>` target in `pom.xml`. Keep runtime dependencies at zero (`provided` and `test` scopes only as declared in `pom.xml`).
- **Formatting & license:** Spotless enforces Google Java Format (AOSP style), import ordering, unused-import removal, and the license header configured in `pom.xml` (before `package`). Always run `spotless:apply` before finishing Java edits.
- **Nullability:** Follow JSpecify conventions (`@NullMarked` / `@Nullable`). Validate public non-null parameters with `Objects.requireNonNull(...)`.
- **API design:** Make concrete implementation classes `final`. Maintain complete Javadocs on all public and protected APIs (Javadoc JAR generation runs automatically during `package`).
- **Generated files:** `flatten-maven-plugin` creates `.flattened-pom.xml` during `process-resources` (triggered by phases such as `test`, `package`, or `verify`) and deletes it during `clean`; run `./mvnw clean` if it needs removal.

## Concurrency and lifecycle invariants
Preserve these invariants whenever modifying delayer implementations:

1. **Thread confinement (`AbstractDelayer`):** `delay(...)` and `reset()` must execute on the bound thread and throw `WrongThreadException` otherwise. `cancel()`, `isDelaying()`, `isCanceled()`, and `isInterrupted()` must remain lock-free and safe to call from any thread.
2. **Non-interrupting cancellation:** `cancel()` must wake a parked thread via `LockSupport.unpark(thread)`—never `Thread.interrupt()`—and must not alter the thread's interrupt status.
3. **Sticky states & interrupt preservation:** `CANCELED` and `INTERRUPTED` are terminal until `reset()` is called on the bound thread. An external interrupt must remain set when `delay(...)` throws `InterruptedDelayException`; only `reset()` may clear it via `Thread.interrupted()`. If `onDelay(long)` catches `InterruptedException`, it must restore the interrupt flag before returning.
4. **Reentrancy & zero/negative durations:** Re-entrant `delay(...)` calls while in `State.DELAYING` must throw `IllegalStateException`. Even when `duration <= 0` or `deadline <= System.nanoTime()`, validate thread confinement and sticky `CANCELED`/`INTERRUPTED` states before returning.
5. **Service registry (`AbstractDelayerService`):** Provision `Delayer` instances lazily inside `delay(...)` and expunge dead threads (`!thread.isAlive()`) during provisioning. Never call registry-mutating methods inside `onProvideDelayer(Thread)`, which runs inside `ConcurrentHashMap.computeIfAbsent`. After `close()`, all operations except `isClosed()` and `close()` must throw `IllegalStateException`.

## Test conventions
Tests use JUnit Jupiter and the JUnit Platform Suite:
- Place package-private test classes in `io.github.nullumie.jdelayer.test`.
- **Suite registration:** Surefire executes only the suite class configured in `pom.xml` (`<includes>`). Register every new `*Test.java` class in its `@SelectClasses` list, or it will not execute.
- Group related cases with `@Nested` and `@DisplayName`.
- Name test methods `subject_condition_expectedOutcome` (e.g., `method_whenInvalidInput_throwsException`).
- Use `@ParameterizedTest`, `Named<...>`, and `@MethodSource` for multi-overload matrices.
- Coordinate multithreaded tests with `CountDownLatch` and `thread.join(timeout)`—never arbitrary `Thread.sleep` calls. Always clear thread interrupt flags in `finally` blocks.

## Definition of done
Before completing a task, verify and update the following as needed:
- **Code & build:** Run `./mvnw spotless:apply test javadoc:javadoc -Pintegration` and confirm zero warnings, errors, or leftover `.flattened-pom.xml` files (run `./mvnw clean` if `.flattened-pom.xml` was generated).
- **Javadocs:** Update `@param`, `@return`, `@throws`, `@see`, and thread-safety/state-transition notes for any modified public or protected APIs.
- **`docs/llm/usage.txt`:** Written strictly for **external AI agents integrating this library as a dependency in another project** (never include repository build, test, or contributor internals). Explicitly name all public interfaces, concrete implementations, and public exceptions or error types. Sync with actual public APIs, behavior, examples, and consumer-facing package metadata (coordinates/package name, version, language/runtime target, license, and runtime dependencies). Verify every claim against source and tests; never document unimplemented behavior.
- **`llms.txt`:** Concise entry point for **external AI agents using this library as a dependency**, focused on choosing and safely using the public API. Structure it per the `llms.txt` convention: an H1 title, a short blockquote summary, concise H2 guidance sections, and a final `## Documentation` H2 section containing a bulleted Markdown link list (`- [Title](path): description`) pointing to `docs/llm/usage.txt` and `README.md`. Update if public APIs, usage guidance, or consumer-facing package metadata change; never include contributor instructions or duplicate `usage.txt`.
- **`README.md`:** Update if user-facing APIs, installation metadata, behaviors, examples, or links changed. Match existing file styles.
