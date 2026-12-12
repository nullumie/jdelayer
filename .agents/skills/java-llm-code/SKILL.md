---
name: java-llm-code
description: Write, refactor, or review production Java code under src/main/java and JUnit Jupiter unit tests under src/test/java following this repository's build setup (Maven/Gradle), conditional JSpecify nullness annotations, conditional Spotless formatting, Interface -> Abstract -> Implementation API design, exact class member ordering, validate/ensure helpers, and test suite conventions. Trigger when asked to implement features, fix bugs, refactor classes, design APIs, review/audit Java source code, or write/update/audit JUnit tests. Do NOT trigger for documentation/Javadocs/README/commits (handled by java-llm-docs).
---

# Java Implementation, Style & Tests (`java-llm-code`)

Write, refactor, and review idiomatic, cleanly structured Java production code (`src/main/java`, `module-info.java`) and JUnit Jupiter unit tests (`src/test/java`) tailored to the active project's build tool, dependencies, formatting setup, and strict code style.

## 1. Build-Tool & Feature Detection

Before writing, refactoring, or reviewing any `.java` file, inspect the repository root (and relevant submodule build file in multi-module repos):

1. **Auto-Detect Build Tool & Module Scope (`<build_tool>`):**
   * `pom.xml` at root -> `"maven"` (compile: `mvn test-compile`, test: `mvn test`, Spotless: `mvn spotless:apply` / `mvn spotless:check`).
   * `build.gradle` or `build.gradle.kts` at root -> `"gradle"` (compile: `./gradlew testClasses`, test: `./gradlew test`, Spotless: `./gradlew spotlessApply` / `./gradlew spotlessCheck`—use `gradlew.bat` on Windows if needed).
   * **Multi-Module Scoping:** When editing files inside a submodule of a multi-module project, scope compile and test commands to that module (`mvn test-compile -pl <module>`, `mvn test -pl <module>` or `./gradlew :<module>:testClasses`, `./gradlew :<module>:test`) to avoid unnecessary reactor builds.
2. **Detect Java Release & JPMS:**
   * Read the target Java release version (`<maven.compiler.release>` / `maven-compiler-plugin` in Maven; `java.toolchain.languageVersion` / `options.release` in Gradle) so generated syntax matches the project's language level.
   * Check `module-info.java` if present to respect `exports`, `requires`, and `opens` boundaries.
3. **Conditional JSpecify Detection (`<uses_jspecify>`):**
   * Check the project's build files for `org.jspecify:jspecify` (typically `<scope>provided</scope>` in Maven or `compileOnly` in Gradle) or existing `org.jspecify.annotations.*` imports in `src/main/java`.
   * **If present:** Apply JSpecify nullness conventions (`@NullMarked` in `package-info.java` and `@Nullable` type-use annotations).
   * **If absent:** Do **not** add `org.jspecify` imports or dependency entries unless the user explicitly asks to adopt JSpecify; use standard `Objects.requireNonNull(...)` checks instead.
4. **Conditional Spotless Detection (`<uses_spotless>`):**
   * Check the project's build files for `spotless-maven-plugin` (Maven) or `com.diffplug.spotless` (Gradle).
   * **If present:** Run `mvn spotless:apply` or `./gradlew spotlessApply` after modifying Java files (or `spotless:check` / `spotlessCheck` during read-only reviews).
   * **If absent:** Format code cleanly matching surrounding files without invoking Spotless.
5. **Read-Only `.agents/settings.json` & External Dependency Lookup:**
   * Never create or modify `.agents/settings.json` from this skill.
   * **Mandatory First Step:** Whenever writing, refactoring, reviewing, or auditing code that references non-JDK third-party Java libraries (`java.*` / `javax.*` excluded), check `.agents/settings.json` -> `"java-llm-docs.dependencies"` **before** searching `~/.m2` or `~/.gradle` caches:
     * Match by **library `"name"`** (case-insensitive) mentioned in the prompt **or** by **longest-prefix matching** on the imported package(s) in the target `.java` file(s).
     * Resolve `"entry_file"` relative to the repository root (note that it may point to a path outside the repository root, such as a sibling directory).
     * **If listed and `"entry_file"` is readable on disk:** Delegate to the **Reader** workflow in `.agents/skills/java-llm-docs/SKILL.md` first to read its LLM documentation and package docs.
     * **Fallback to `-sources.jar` / bytecode:** Only read the library's `-sources.jar` from `~/.m2/repository/...` or `~/.gradle/caches/modules-2/files-2.1/...` (via `unzip -p <sources-jar> <package/path/ClassName.java>`, never extracting into the workspace) or `javap -cp <binary-jar> <fqcn>` if the dependency is unlisted, `"entry_file"` is missing or unreadable, or the LLM docs lack a specific implementation detail needed for the task.

## 2. Role Routing & Execution Rules

Load **only** the reference file(s) needed for the user's request:
* **Production Code (`src/main/java` / `module-info.java`):** Read [Style and Conventions](references/style-and-conventions.md). Read sibling classes in the target package (`package-info.java`, existing interfaces/abstract bases, shared `*Utils` helpers, and custom exceptions) before editing so naming, static imports, package visibility, and design patterns stay consistent.
* **Unit Tests (`src/test/java`):** Read [JUnit Jupiter Test Guide](references/junit-tests.md) (and [Style and Conventions](references/style-and-conventions.md) for general Java formatting/modifier alignment).
* **Combined Feature + Tests:** Implement and compile `src/main/java` first via [Style and Conventions](references/style-and-conventions.md), then write/update and run tests via [JUnit Jupiter Test Guide](references/junit-tests.md).
* **Read-Only Review vs. Edit Mode:** If the user asks to *review*, *check*, or *audit* code or tests without requesting edits, follow **Section 1** (including Step 1.5 dependency doc lookups) and report findings without modifying files; otherwise apply changes, run Spotless (if `<uses_spotless>` is true), and verify compilation/tests (`mvn test-compile` / `mvn test` or `./gradlew testClasses` / `./gradlew test`).
* **Build & Test Failure Recovery:** If compilation, Spotless verification, or test execution fails, inspect the exact compiler or test failure output and fix the root cause in code or test setup—never weaken assertions, delete failing tests, or suppress compiler warnings to make a build pass.
* **Post-Change Handoff:** Do **not** edit `llms.txt`, `docs/llm/**`, `README.md`, or Javadocs unless requested—hand off to `java-llm-docs` when documentation needs updating.
