# AGENTS.md

Guidance for AI coding agents maintaining this Java library. Resolve the project name from `<name>` in `pom.xml`, the repository directory name from `<artifactId>` in `pom.xml`, and the root Java package from `src/main/java/`.

> **Meta-rule:** Do not edit `AGENTS.md` unless explicitly instructed. If a task alters build commands, test rules, dependencies, doc layout, or architectural invariants, list the needed `AGENTS.md` updates in your final summary.

## Repository layout

- `src/main/java/<root-package-path>/` — Core library public APIs and implementations (`module-info.java` if JPMS)
- `src/test/java/<root-package-path>/test/` — Test suite entry point and `*Test.java` test classes
- `docs/llm/index.txt` — Package index linking via relative paths to `package/<full.package.name>.txt`
- `docs/llm/package/<full.package.name>.txt` — Self-contained API reference for a single public package
- `llms.txt` — Entry point for external AI agents adding this library as a dependency
- `licenses/` — License files and header template enforced by Spotless

## Build, format, and test

Use the Maven Wrapper (`./mvnw` on Unix/macOS; `.\mvnw.cmd` on Windows PowerShell). The default `feature` profile sets `maven.test.skip=true` and `spotless.skip=true` while keeping `skipPublishing=true` and `gpg.skip=true`; override via `-D` flags rather than activating `integration` or `production`.

- **Compile main & tests:** `./mvnw test-compile -Dmaven.test.skip=false`
- **Run tests (all / single):** `./mvnw test -Dmaven.test.skip=false` | `./mvnw test -Dmaven.test.skip=false -Dtest=ClassNameTest`
- **Format (apply / check):** `./mvnw spotless:apply -Dspotless.skip=false` | `./mvnw spotless:check -Dspotless.skip=false`
- **Validate Javadocs:** `./mvnw javadoc:javadoc`
- **Pre-completion check:** `./mvnw spotless:apply test javadoc:javadoc -Dmaven.test.skip=false -Dspotless.skip=false`
- **Cleanup:** `flatten-maven-plugin` creates `.flattened-pom.xml` during `process-resources` (`test`, `package`, `verify`) and removes it on `clean`; run `./mvnw clean` if it remains.

## Architectural invariants

- **Strict dependency scope:** Keep dependencies strictly limited to those declared in `pom.xml`; never introduce unapproved runtime dependencies.
- **Thread confinement (`AbstractDelayer`):** `delay(...)` and `reset()` must execute on the bound thread and throw `WrongThreadException` otherwise. `cancel()`, `isDelaying()`, `isCanceled()`, and `isInterrupted()` must remain lock-free and safe to call from any thread.
- **Non-interrupting cancellation:** `cancel()` must wake a parked thread via `LockSupport.unpark(thread)`—never `Thread.interrupt()`—and must not alter the thread's interrupt status.
- **Sticky states & interrupt preservation:** `CANCELED` and `INTERRUPTED` are terminal until `reset()` is called on the bound thread. An external interrupt must remain set when `delay(...)` throws `InterruptedDelayException`; only `reset()` may clear it via `Thread.interrupted()`. If `onDelay(long)` catches `InterruptedException`, it must restore the interrupt flag before returning.
- **Reentrancy & zero/negative durations:** Re-entrant `delay(...)` calls while in `State.DELAYING` must throw `IllegalStateException`. Even when `duration <= 0` or `deadline <= System.nanoTime()`, validate thread confinement and sticky `CANCELED`/`INTERRUPTED` states before returning.
- **Service registry (`AbstractDelayerService`):** Provision `Delayer` instances lazily inside `delay(...)` and expunge dead threads (`!thread.isAlive()`) during provisioning. Never call registry-mutating methods inside `onProvideDelayer(Thread)`, which runs inside `ConcurrentHashMap.computeIfAbsent`. After `close()`, all operations except `isClosed()` and `close()` must throw `IllegalStateException`.

## Skills

- **`java-llm-code` (`.agents/skills/java-llm-code/SKILL.md`):** Use for all production Java code (`src/main/java`, `module-info.java` via `references/style-and-conventions.md`) and JUnit Jupiter tests (`src/test/java` via `references/junit-tests.md`).
- **`java-llm-docs` (`.agents/skills/java-llm-docs/SKILL.md`):** Use for LLM docs (`llms.txt`, `docs/llm/**`), Javadocs (`/** ... */`, `package-info.java`), `README.md`, `.agents/settings.json` (`"java-llm-docs"`), git commit messages (`references/commits.md`), and **first-step** third-party dependency lookups (always check `.agents/settings.json` -> `"java-llm-docs.dependencies"` by `"name"` or package prefix and read its `entry_file`—including sibling repo paths—before inspecting `-sources.jar` caches).

## Definition of done

- **Code & build:** Run `./mvnw spotless:apply test javadoc:javadoc -Dmaven.test.skip=false -Dspotless.skip=false` with zero warnings or errors, and run `./mvnw clean` if `.flattened-pom.xml` was generated.
- **Docs & Javadocs:** Whenever public/protected APIs, dependencies, or packages change, update Javadocs, `llms.txt`, `docs/llm/**`, and `README.md` via `java-llm-docs`.
