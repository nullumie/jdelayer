---
name: llm-docs-maintainer
description: Generate, update, sync, verify, or audit LLM-facing API documentation (configured via .skill-config.json) for external AI agents consuming this Java Maven library. Trigger when asked to document a module/package/class, sync LLM docs with git changes, or check/audit/lint LLM docs for drift.
---

# LLM Documentation Maintainer

Maintain accurate, centralized, self-contained API documentation at the configured output paths (`entry_file`, `index_file`, and `package_path`) for **external AI agents** integrating this library into another project.

## Configuration & Path Resolution

Before running any workflow, read only the `"llm-docs.maintainer"` object from `.skill-config.json` at the repository root (if present) to override these defaults (strip leading `./` when formatting Markdown links):
* **`<entry_file>`**: Root entry-point file (default: `llms.txt`)
* **`<index_file>`**: Package index file (default: `docs/llm/index.txt`)
* **`<package_path>`**: Directory storing per-package docs at `<package_path>/<full.package.name>.txt` (default: `docs/llm/package`)

## Non-Negotiable Constraints
* **Consumer-Only Lens:** Write strictly for external callers. Never include contributor setup, Maven build/test commands (`mvn test`), internal `impl` details, or TODOs.
* **Published Modules Only:** For multi-module reactors, inspect the root `pom.xml` `<modules>` list and child `pom.xml` files. Exclude non-published reactor modules (such as internal test harnesses, benchmarks, samples, or modules with `<maven.deploy.skip>true</maven.deploy.skip>`).
* **Zero Hallucination:** Every signature, default value, exception, and behavior must be directly verified in `src/main/java` and `src/test/java` (or `<module>/src/main/java` and `<module>/src/test/java`). If behavior is ambiguous in source, state the exact observed behavior—never guess.
* **Package-Level Atomicity:** When writing or fixing a package doc, always inspect and regenerate the **entire public API** of the enclosing package (`<package_path>/<full.package.name>.txt`), even if only one class changed.
* **Visibility Boundaries:**
  * Include `public` types and `public`/`protected` members of non-`final` public types.
  * **Flatten inherited public methods** if a `public` class extends a package-private (`default` visibility) superclass, since external callers cannot see the superclass.
  * Exclude package-private types/members, `private` members, and packages not exported in `module-info.java` (if JPMS is used).
* **External & Cross-Package Types:**
  * **Same-Repo Packages:** Do **not** add Markdown links between `<package_path>/*.txt` files or duplicate another package's API—external agents already resolve same-repo types via `<index_file>`. Use plain or fully qualified Java type names.
  * **No Local Workspace Paths:** Never copy local/relative workspace paths from `AGENTS.md` or other config files into `<entry_file>`, `<index_file>`, or `<package_path>/*.txt`.
  * **Third-Party Types:** Reference external dependency types by their fully qualified Java class name without inventing external links.
  * **Documented External Libraries:** If a public signature or usage example depends on an external package configured under `"llm-docs.reader"` in `.skill-config.json`, use the `llm-docs-reader` skill to verify that external type's contract and usage, while still referencing it solely by its fully qualified Java class name (never copy local paths or duplicate the external library's docs).

---

## Execution Modes

Select the workflow below based on how the user invoked the skill:
* **Target Mode:** User names a specific module, package, class, or file -> Run **Phase 2 -> Phase 3**.
* **Git-Diff Mode:** User asks to sync LLM docs for uncommitted changes, staged changes, a branch, or a commit range -> Run **Phase 1 -> Phase 2 -> Phase 3**.
* **Audit Mode:** User asks to audit, lint, verify, or check LLM docs for missing packages or stale signatures -> Run **Audit Workflow** (strictly read-only; do not modify files unless explicitly instructed to auto-fix).

---

### Audit Workflow (Audit/Lint Mode Only)

Perform a read-only scan across all published Maven modules and output a structured diagnostic report without rewriting valid files.

1. **Discover Project & Published Public Surface:**
   * Read root `pom.xml` (`<name>`, `<groupId>`, `<artifactId>`, `<version>`, `<modules>`, `<maven.compiler.release>`, `<licenses>`, and any `<packaging>pom</packaging>` BOM module).
   * For each published `pom.xml`, record its `artifactId`, runtime `<dependencies>`, and `src/main/java/module-info.java` exports (if present).
   * Scan all `src/main/java/**/*.java` files in published modules to identify every package containing at least one exported `public` top-level type, its owning `artifactId`, and all `public`/`protected` signatures.
   * Flag any **split packages** (the same Java package containing public types across two different published modules).
2. **Audit `<entry_file>`:**
   * Verify `<entry_file>` exists and accurately reflects the project's coordinates, Java version, runtime dependencies, license name/SPDX, and valid relative links to `<index_file>` and `README.md`.
   * Verify it uses the **Single-Module** layout if there is only 1 published artifact, or the **Multi-Module** layout (with the `Published Modules` table) if there are 2+ published artifacts.
   * Check that no detailed Java code examples, local workspace `../` paths, or contributor commands appear in `<entry_file>`.
3. **Audit `<index_file>`:**
   * Verify `<index_file>` exists and that every `.txt` file in `<package_path>/` is listed once with a valid relative path from `<index_file>`'s parent directory to `<package_path>/<name>.txt` and an accurate `Public types:` list (plus owning `(`artifactId`)` for multi-module repos).
   * Flag any broken links or unlisted package files.
4. **Audit `<package_path>/*.txt`:**
   * **Missing Docs (`MISSING`):** Public package in `src/main/java` has no corresponding `<package_path>/<pkg>.txt`.
   * **Orphaned Docs (`ORPHANED`):** `<package_path>/<pkg>.txt` exists, but the package/module was deleted, skipped from deploy, or has no exported `public` types.
   * **Signature & Type Drift (`DRIFT`):** Compare documented public types, constructors, methods, parameter types, return types, exceptions, and `sealed` permits against `src/main/java`. Flag missing types, removed types, or mismatched signatures.
   * **Rule Violations (`LINT`):** Flag forbidden content (Maven/Gradle XML/Kotlin/Groovy snippets inside `<index_file>` or `<package_path>/*.txt`, local `../` paths, redundant cross-package Markdown links, contributor/build instructions, or missing required headers/agent instructions).
5. **Emit Audit Report:**
   * Present findings grouped by severity (`MISSING`, `ORPHANED`, `DRIFT`, `LINT`, `METADATA_DRIFT`).
   * If zero issues are found, report `PASS: All LLM docs match the public API.`
   * If issues are found, end by asking the user if they want you to repair the flagged files (which then runs **Phase 2 -> Phase 3** exclusively on those flagged targets).

---

### Phase 1: Git-Diff Discovery (Git-Diff Mode Only)

1. **Collect Changed Paths:**
   * If no commit/branch ref is specified, inspect all working tree changes (staged, unstaged, and untracked):
     ```bash
     git status --porcelain
     git diff --name-status HEAD
     ```
   * If a branch or commit range is specified (e.g., `main..HEAD` or `HEAD~3`), run:
     ```bash
     git diff --name-status <range>
     ```
2. **Map Diffs to Documentation Targets:**
   * **Root `pom.xml` or any published `<module>/pom.xml` modified:** Flag `<entry_file>` (and `<index_file>` if modules were added/removed) for metadata/dependency review.
   * **`**/src/main/java/**/module-info.java` modified:** Check if `exports` changed; flag newly exported packages for creation and unexported packages for deletion.
   * **`**/src/main/java/**/*.java` modified, added, or deleted:** Check that the enclosing module is a published module, then extract the full Java package name from the path after `src/main/java/` (`src/main/java/com/foo/bar/Baz.java` or `module-a/src/main/java/com/foo/bar/Baz.java` -> `com.foo.bar`) and add to the target set (deduplicated).
   * **`**/src/test/java/**/*.java` only:** Check whether tests reveal new edge cases or behavioral contracts for an existing public package; if not, report that no public API docs require updates and exit.
   * **All other files:** Ignore unless `README.md` link description in `<entry_file>` is affected.
3. **Summarize Plan Briefly:** Before writing files, state which packages (and/or `<entry_file>`) were detected as impacted by the git diff.

---

### Phase 2: Inspect Source & Tests

For each target package:
1. Read root `pom.xml` (and `<module>/pom.xml` if multi-module) for `<name>`, `groupId`, `artifactId`, `version`, `<maven.compiler.release>`, runtime dependencies, and `<licenses>`.
2. Read **every** `.java` file in the target package directory under `src/main/java/` (and `module-info.java` if present).
3. Read corresponding unit/integration tests under `src/test/java/` to capture real usage patterns, edge cases, and concurrency guarantees.
4. Audit the exported `public` surface:
   * Top-level and nested `class`, `interface`, `enum`, `record`, `@interface`.
   * `sealed` `permits` clauses, generic bounds, nullability annotations (`@Nullable`, `@NotNull`, JSpecify), and runtime/checked exceptions.

---

### Phase 3: Write & Sync Files

1. **Package Reference (`<package_path>/<full.package.name>.txt`):**
   * Generate or overwrite the file using **Specification 3** below (without Maven/Gradle XML/DSL snippets).
   * If a target package was deleted or no longer exports any `public` types, remove `<package_path>/<full.package.name>.txt`.
2. **Package Index (`<index_file>`):**
   * Reconcile `<index_file>` against the exact `.txt` files present in `<package_path>/` (add new packages, remove deleted ones, update public type lists).
3. **Root Entry Point (`<entry_file>`):**
   * Update `<entry_file>` if `pom.xml` metadata changed, published modules were added/removed, or high-level API selection guidance changed.
4. **Final Verification Pass:**
   * Cross-check every method signature and code snippet in your generated docs against the `.java` files to confirm parameter order, return types, generic bounds, and package imports are 100% accurate.

---

## File Specifications

### 1. `<entry_file>` (Root Entry Point)
Concise dependency and routing guide. **Do not include detailed Java code examples.**

Choose the variant below based on the number of published Maven artifacts:

#### Variant A: Single-Module Repository (1 Published Artifact)
Omit the `Published Modules` table and fold `Artifact ID` and `Runtime Dependencies` directly into `Installation & Requirements`:

````markdown
# <pom.xml name>

> [One-to-two sentence summary of what the library solves for external callers.]

## Installation & Requirements
* **Root Package:** `<root.package>`
* **Group ID:** `<groupId>`
* **Artifact ID:** `<artifactId>`
* **Version:** `<version>`
* **Java Version:** Java `<maven.compiler.release>`+
* **License:** [License Name] (`<SPDX-Identifier>`)
* **Runtime Dependencies:** [List runtime dependencies or "None (zero-dependency)"]

### Maven
```xml
<dependency>
  <groupId>...</groupId>
  <artifactId>...</artifactId>
  <version>...</version>
</dependency>
```

### Gradle (Kotlin DSL)
```kotlin
implementation("groupId:artifactId:version")
```

### Gradle (Groovy DSL)
```groovy
implementation 'groupId:artifactId:version'
```

## Choosing an API
[Concise guidance helping an agent pick the right entry-point class or package for common goals.]

## Documentation
* [API Package Index](<relative-path-to-index_file>): Complete map of public packages and exported types.
* [README](<relative-path-to-README.md>): Human-oriented overview and quickstart.
````

#### Variant B: Multi-Module Repository (2+ Published Artifacts)
Include the `Published Modules` table (plus BOM snippets if a BOM is published):

````markdown
# <root pom.xml name>

> [One-to-two sentence summary of what the library solves for external callers.]

## Installation & Requirements
* **Root Package:** `<root.package>`
* **Group ID:** `<groupId>`
* **Version:** `<version>`
* **Java Version:** Java `<maven.compiler.release>`+
* **License:** [License Name] (`<SPDX-Identifier>`)

### Published Modules

| Artifact ID | Purpose | Runtime Dependencies |
| :--- | :--- | :--- |
| `<project>-bom` *(if present)* | Maven BOM aligning versions across all modules | None |
| `<project>-core` | Core client and domain model | None (zero-dependency) |
| `<project>-jackson` | Optional Jackson serialization support | `com.fasterxml.jackson.core:jackson-databind` |

### Maven
```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>...</groupId>
      <artifactId>...-bom</artifactId>
      <version>...</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependency>
  <groupId>...</groupId>
  <artifactId>...-core</artifactId>
  <version>...</version>
</dependency>
```

### Gradle (Kotlin DSL)
```kotlin
implementation(platform("groupId:...-bom:version")) // if BOM exists
implementation("groupId:...-core:version")
```

### Gradle (Groovy DSL)
```groovy
implementation platform('groupId:...-bom:version') // if BOM exists
implementation 'groupId:...-core:version'
```

## Choosing a Module & API
[Concise guidance helping an agent pick the right artifact(s) and entry-point classes for common goals.]

## Documentation
* [API Package Index](<relative-path-to-index_file>): Complete map of published modules, public packages, and exported types.
* [README](<relative-path-to-README.md>): Human-oriented overview and quickstart.
````

---

### 2. `<index_file>` (Package Index)
Strictly focused on **code usage**. Omit Maven/Gradle snippets and build instructions.

````markdown
# <pom.xml name> API Package Index

> **Agent Instruction:** Read only the `<relative-package-dir>/<full.package.name>.txt` file(s) containing the types you need. Do not inspect library source code or bytecode unless deep debugging or writing a custom subclass.

## Package Relationships
[2-4 sentences explaining how packages (and modules, if multi-module) depend on or compose with each other.]

## Packages
* [com.example.core](<relative-package-dir>/com.example.core.txt): One-sentence package purpose. Public types: `Client`, `ClientBuilder`, `Client.Config`.
* [com.example.jackson](<relative-package-dir>/com.example.jackson.txt) (`<project>-jackson`): One-sentence package purpose. Public types: `JacksonCodec`.
````
*Rules for `<index_file>`:*
* `<relative-package-dir>` must be the relative path from `<index_file>`'s parent directory to `<package_path>` (e.g., `package` when `<index_file>` is `docs/llm/index.txt` and `<package_path>` is `docs/llm/package` — no leading `/`).
* For **multi-module** repos, include the owning `(`artifactId`)` right after the package link. For **single-module** repos, omit the redundant `(`artifactId`)` tag.
* Every `public` top-level and nested type in that package must appear in `Public types:`.

---

### 3. `<package_path>/<full.package.name>.txt` (Package Reference)
Strictly focused on **code usage**. Omit Maven/Gradle XML/DSL snippets and build instructions.

````markdown
# <full.package.name>

> **Module:** `<artifactId>` *(include this line only in multi-module repositories)*  
> **Agent Instruction:** This document is self-contained for `<full.package.name>`. Do not inspect library source code or bytecode unless deep debugging or writing custom subclasses.

## Public Types
* `TypeName` (`class` | `interface` | `enum` | `record` | `@interface`)
* `Outer.Inner` (`record`)

---

## `TypeName`
[1-2 sentences on responsibility and when to instantiate/use it.]

* **Thread Safety:** [e.g., Immutable and thread-safe / Stateful; external synchronization required]
* **Lifecycle & State:** [e.g., Must call `close()` via try-with-resources; throws `IllegalStateException` after shutdown]

### Constructors & Factories
* `public static TypeName create(String endpoint)` — [Behavior, null handling, exceptions thrown.]

### Methods
* `public Result execute(Request req) throws TimeoutException` — [Behavior, edge cases, return guarantees.]

---

## Verified Usage Examples

### [Scenario Name]
```java
// Working, self-contained Java example verified against src/test/java
```
````
