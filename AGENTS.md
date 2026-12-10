# AGENTS.md

Guidance for AI coding agents maintaining this Java library. Resolve the project name from `<name>` in `pom.xml`, the repository directory name from `<artifactId>` in `pom.xml`, and the root Java package from `src/main/java/`.

> **Meta-rule:** Do not edit `AGENTS.md` unless explicitly instructed. If a task alters build commands, test rules, dependency versions, documentation layout, or architectural invariants documented here, list the required `AGENTS.md` updates in your final summary instead.

## Repository layout

- `src/main/java/<root-package-path>/` — Core library public APIs and implementations
- `src/test/java/<root-package-path>/test/` — Test suite entry point and `*Test.java` test classes
- `docs/llm/index.txt` — Package index linking via relative paths to `package/<full.package.name>.txt`
- `docs/llm/package/<full.package.name>.txt` — Self-contained API reference for a single public package
- `llms.txt` — Entry point for external AI agents adding this library as a dependency in another project
- `licenses/` — License files and header template enforced by Spotless

## Build, format, and test

Use the Maven Wrapper (`./mvnw` on Unix/macOS; `.\mvnw.cmd` on Windows PowerShell). The default `feature` profile sets `maven.test.skip=true` and `spotless.skip=true` while keeping `skipPublishing=true` and `gpg.skip=true`; override these via `-D` flags rather than activating `integration` or `production`.

- **Compile main & tests:** `./mvnw test-compile -Dmaven.test.skip=false`
- **Run full test suite:** `./mvnw test -Dmaven.test.skip=false`
- **Run single test class:** `./mvnw test -Dmaven.test.skip=false -Dtest=ClassNameTest`
- **Format & apply headers:** `./mvnw spotless:apply -Dspotless.skip=false`
- **Check formatting:** `./mvnw spotless:check -Dspotless.skip=false`
- **Validate Javadocs:** `./mvnw javadoc:javadoc`
- **Pre-completion check:** `./mvnw spotless:apply test javadoc:javadoc -Dmaven.test.skip=false -Dspotless.skip=false`

## Project conventions

- **Java & dependencies:** Match `<maven.compiler.release>` in `pom.xml`. Keep dependencies strictly limited to those declared in `pom.xml`; never introduce unapproved runtime dependencies.
- **Formatting & license:** Spotless enforces Google Java Format (AOSP style), import ordering, unused-import removal, and the license header configured in `pom.xml` (placed before `package`). Always run `spotless:apply` after Java edits.
- **Nullability:** Follow JSpecify conventions (`@NullMarked` / `@Nullable`). Validate public non-null parameters with `Objects.requireNonNull(...)`.
- **API design:** Make concrete implementation classes `final`. Maintain complete Javadocs on all public and protected APIs (Javadoc JAR generation runs automatically during `package`).
- **Generated files:** `flatten-maven-plugin` creates `.flattened-pom.xml` during `process-resources` (triggered by phases like `test`, `package`, or `verify`) and deletes it during `clean`; run `./mvnw clean` if it remains after a build.

## Architectural invariants

1. **Thread confinement (`AbstractDelayer`):** `delay(...)` and `reset()` must execute on the bound thread and throw `WrongThreadException` otherwise. `cancel()`, `isDelaying()`, `isCanceled()`, and `isInterrupted()` must remain lock-free and safe to call from any thread.
2. **Non-interrupting cancellation:** `cancel()` must wake a parked thread via `LockSupport.unpark(thread)`—never `Thread.interrupt()`—and must not alter the thread's interrupt status.
3. **Sticky states & interrupt preservation:** `CANCELED` and `INTERRUPTED` are terminal until `reset()` is called on the bound thread. An external interrupt must remain set when `delay(...)` throws `InterruptedDelayException`; only `reset()` may clear it via `Thread.interrupted()`. If `onDelay(long)` catches `InterruptedException`, it must restore the interrupt flag before returning.
4. **Reentrancy & zero/negative durations:** Re-entrant `delay(...)` calls while in `State.DELAYING` must throw `IllegalStateException`. Even when `duration <= 0` or `deadline <= System.nanoTime()`, validate thread confinement and sticky `CANCELED`/`INTERRUPTED` states before returning.
5. **Service registry (`AbstractDelayerService`):** Provision `Delayer` instances lazily inside `delay(...)` and expunge dead threads (`!thread.isAlive()`) during provisioning. Never call registry-mutating methods inside `onProvideDelayer(Thread)`, which runs inside `ConcurrentHashMap.computeIfAbsent`. After `close()`, all operations except `isClosed()` and `close()` must throw `IllegalStateException`.

## Java LLM Documentation
* In any Java repository (containing `pom.xml`, `build.gradle`, or `build.gradle.kts`), use the `java-llm-docs` skill (`.agents/skills/java-llm-docs/SKILL.md`) for all tasks involving LLM-facing API documentation (`llms.txt`, `docs/llm/index.txt`, `docs/llm/package/*.txt`) or `"java-llm-docs"` in `.agents/settings.json`:
  * **Reading & Dependency Lookup:** When summarizing a Java project via its LLM docs, or when writing/debugging code that uses external Java libraries (configured under `"java-llm-docs.dependencies"` in `.agents/settings.json` or via local Maven/Gradle `-sources.jar` fallback), apply the **Reader** workflow.
  * **Writing, Syncing & Auditing:** When generating package docs, updating `"java-llm-docs"` in `.agents/settings.json`, syncing docs with `git diff` or build changes, or auditing/auto-repairing docs for drift, apply the **Writer** / **Maintainer** workflows.

## README Maintenance
* In any Java repository (containing `pom.xml`, `build.gradle`, or `build.gradle.kts`), when creating, updating, syncing, or auditing `README.md` for human developers, use the `readme` skill (`.agents/skills/readme/SKILL.md`).

## Git Commits
* Whenever preparing a git commit, reviewing staged changes, or drafting, validating, or amending commit messages, use the `conventional-commits` skill (`.agents/skills/conventional-commits/SKILL.md`).

## Test conventions
* Run tests with `mvn test`. Whenever writing, updating, refactoring, or auditing tests under `src/test/java`, follow the instructions in `.agents/skills/junit-tests/SKILL.md` (`junit-tests` skill).

## Definition of done

Before completing a task, verify and update the following as needed:

- **Code & build:** Run `./mvnw spotless:apply test javadoc:javadoc -Dmaven.test.skip=false -Dspotless.skip=false` and confirm zero warnings, errors, or leftover `.flattened-pom.xml` files (run `./mvnw clean` if `.flattened-pom.xml` was generated).
- **Javadocs:** Update `@param`, `@return`, `@throws`, `@see`, and thread-safety/state-transition notes for any modified public or protected APIs.
- **LLM documentation:** Update `llms.txt`, `docs/llm/index.txt`, and `docs/llm/package/<full.package.name>.txt` per the **LLM documentation** section whenever public APIs, dependencies, or packages change.
- **`README.md`:** Update if user-facing APIs, installation metadata, behaviors, examples, or links changed.
