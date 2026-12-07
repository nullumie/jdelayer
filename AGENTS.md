# AGENTS.md

Guidance for AI coding agents maintaining **JDelayer** (`io.github.nullumie.jdelayer`).

> **Meta-rule:** Do not edit `AGENTS.md` unless explicitly instructed. If a task alters build commands, test rules, dependency versions, documentation layout, or architectural invariants documented here, list the required `AGENTS.md` updates in your final summary instead.


## Repository layout

- `src/main/java/io/github/nullumie/jdelayer/` — Core library public APIs and implementations
- `src/test/java/io/github/nullumie/jdelayer/test/` — Test suite entry point and `*Test.java` test classes
- `docs/llm/index.txt` — Package index linking via relative paths to `package/<full.package.name>.txt`
- `docs/llm/package/<full.package.name>.txt` — Self-contained API reference for a single public package (e.g., `io.github.nullumie.jdelayer.txt`)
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


## Test conventions

Tests use JUnit Jupiter and the JUnit Platform Suite:

- **Package placement:** Place test classes in `src/test/java` under `io.github.nullumie.jdelayer.test`, mirroring the production subpackage hierarchy underneath it.
- **Visibility:** Make test classes `public` when placed in subpackages so the root suite can import them; keep test methods package-private.
- **Class hierarchy coverage:** Write a dedicated, runnable `*Test.java` class for every production class—including `abstract` base classes (using a minimal stub) and every concrete subclass. Never make test classes `abstract`.
- **No duplicate inheritance tests:** Test shared base behavior once in the `abstract` class's `*Test.java`. Subclass `*Test.java` files must test only overridden methods, subclass-specific behavior, or new edge cases.
- **Suite registration:** Surefire executes only the suite configured in `pom.xml` (`<includes>`). Register every new `*Test.java` class in the suite's `@SelectClasses` list (unless using `@SelectPackages`), or it will not run.
- **Organization & naming:** Group related cases with `@Nested` and `@DisplayName`, and name test methods `subject_condition_expectedOutcome`.
- **Parameterized tests:** Use `@ParameterizedTest`, `Named<...>`, and `@MethodSource` for multi-overload matrices.
- **Concurrency:** Coordinate multithreaded tests with `CountDownLatch` and `thread.join(timeout)`—never `Thread.sleep`. Always clear or restore thread interrupt flags in `finally` blocks.


## LLM documentation

Maintain LLM-facing documentation for **external AI agents** integrating this library into another project. Never include contributor instructions, repository build/test commands, or unverified behavior.

When prompted to write or update LLM docs for a specific package, file, or class:

1. Generate or update `docs/llm/package/<full.package.name>.txt` so that it documents the **entire public API of that package**, not just the mentioned class or file.
2. Update `docs/llm/index.txt` so its package links, summaries, and public type lists match `docs/llm/package/`, and update `llms.txt` if high-level API guidance changed.

### `llms.txt`

Concise entry point for external AI agents adding this library as a dependency:

- Include the root package name, dependency coordinates (`groupId`, `artifactId`, `version`), copy-pasteable Maven, Gradle (Kotlin DSL), and Gradle (Groovy DSL) dependency snippets, Java/runtime requirements, license, runtime dependencies, and high-level guidance on choosing between APIs.
- Follow the `llms.txt` structure: an H1 title, a short blockquote summary, concise H2/H3 sections, and a final `## Documentation` H2 section containing a bulleted Markdown link list (`- [Title](path): description`) pointing to `docs/llm/index.txt` and `README.md`.
- Omit detailed Java code examples.


### `docs/llm/` layout & content

Strictly focused on **actual code usage** for external AI agents writing Java code against this library (omit Maven/Gradle dependency snippets and contributor internals):

- **`docs/llm/index.txt` (package index):**
- 
  - Start with an H1 title (`# JDelayer API Package Index`).
  - State upfront that this file is a package index. Instruct external agents to read only the linked `package/<full.package.name>.txt` file(s) containing the types they need, rather than inspecting source or bytecode (unless deep debugging or writing custom subclasses).
  - Include a brief overview of how packages relate and a bulleted Markdown link list pointing to every file under `docs/llm/package/`.
  - Format each list item with a relative path (never a leading slash or `docs/llm/` prefix), a one-sentence package purpose, and all public top-level and nested Java types so agents load only what they need:
    `- [full.package.name](package/<full.package.name>.txt): One-sentence package purpose. Public types: TypeName, Outer.Inner.`
- **`docs/llm/package/<full.package.name>.txt` (self-contained package reference):**
  - Start with an H1 title matching the package name (`# <full.package.name>`).
  - State upfront that it is self-contained for that package's public API so external agents only need to inspect library source or bytecode for deep debugging or custom subclasses.
  - Explicitly name all public top-level and nested Java types in that package.
  - Document method signatures, state transitions, threading semantics, edge cases, and working Java code examples verified against source and tests.


## Commit message guidelines

Use Conventional Commits (`<type>: <imperative summary>`) with a subject line under 72 characters:

- **Types:** `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `chore`, `style`
- **Scopes (optional):** Use `llm` for `docs/llm/**` or `llms.txt`, `agents` for `AGENTS.md`, `ci` for `.github/**`, or a class/package name for targeted code changes.
- **Body:** Omit for small, single-file changes. For multi-file or complex changes, add a blank line after the subject followed by concise bullet points (`- ...`) summarizing *what* changed and *why*.
- **Skip CI (`[skip ci]`):** Append `[skip ci]` to the end of the commit subject line **only** when every changed file matches `*.md`, `docs/llm/**`, `llms.txt`, `.gitignore`, or editor/IDE config files.
- **Never skip CI** if any file under `src/`, `pom.xml`, `licenses/`, `.mvn/`, or `.github/` is added, modified, or deleted—even for Javadoc-only or comment-only edits in `.java` files, since Spotless and `javadoc:javadoc` validate those files.


## Definition of done

Before completing a task, verify and update the following as needed:

- **Code & build:** Run `./mvnw spotless:apply test javadoc:javadoc -Dmaven.test.skip=false -Dspotless.skip=false` and confirm zero warnings, errors, or leftover `.flattened-pom.xml` files (run `./mvnw clean` if `.flattened-pom.xml` was generated).
- **Javadocs:** Update `@param`, `@return`, `@throws`, `@see`, and thread-safety/state-transition notes for any modified public or protected APIs.
- **LLM documentation:** Update `llms.txt`, `docs/llm/index.txt`, and `docs/llm/package/<full.package.name>.txt` per the **LLM documentation** section whenever public APIs, dependencies, or packages change.
- **`README.md`:** Update if user-facing APIs, installation metadata, behaviors, examples, or links changed. Match existing file styles.
