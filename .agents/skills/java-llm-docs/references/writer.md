# Java LLM Docs Writer

Use this guide alongside the active build-tool reference loaded in `SKILL.md` when generating or rewriting `<entry_file>`, `<index_file>`, or `<package_path>/<full.package.name>.txt`.

## 1. Source & Contract Inspection
1. **Metadata & Modules:** Read project coordinates, Java release version, JPMS module names (`module-info.java` or `Automatic-Module-Name`), runtime dependencies, and published modules directly from the build files and source layout defined in the active build-tool reference. Any omitted field on a child module (`name`, `description`, `groupId`, `version`, `license`) inherits from the root build file.
2. **Package-Level Atomicity (Target Resolution):**
   * If the user names a specific module, package, class, or `.java` file path, resolve its enclosing Java package(s) first.
   * Always read **every** `.java` file in each target package under `src/main/java/` or `<module>/src/main/java/` (plus `module-info.java` and matching `src/test/java/` tests), regenerate the entire `<package_path>/<full.package.name>.txt` file, and reconcile `<index_file>` (and `<entry_file>` if missing).
3. **Batching for Large Repos:** When generating or updating more than 10 packages at once, process and write packages in batches of 5–10 packages at a time, reconciling `<index_file>` incrementally after each batch.
4. **Exported Surface & Deprecation Audit:**
   * Record all `public` top-level and nested `class`, `interface`, `enum`, `record`, and `@interface` types, `sealed` `permits` clauses, generic bounds, nullability annotations (`@Nullable`, `@NotNull`, JSpecify), and checked/unchecked exceptions.
   * Tag `@Deprecated` types and members clearly with `[DEPRECATED]` (noting `forRemoval = true` and the recommended replacement from Javadoc if present) so consuming agents avoid them.
5. **External & Third-Party Types:**
   * When a public signature, generic bound, exception, or verified usage example exposes a non-JDK third-party type, consult [Reader Guide](reader.md) to verify that external type's exact contract, nullability, and usage (via `"java-llm-docs.dependencies"` in `.agents/settings.json` if configured, or the `-sources.jar` fallback).
   * Reference the external type **solely by its fully qualified Java class name** in generated docs—never invent external URLs, copy local workspace paths from `"java-llm-docs.dependencies"`, or duplicate the external library's documentation.

## 2. File Specifications

### A. `<entry_file>` (Root Entry Point)
Concise dependency and routing guide. **Do not include detailed Java code examples.**

* **Summary & Agent Instruction Blockquote:** Populate the first blockquote line with the build-file description if present (or a concise 1–2 sentence summary verified from the codebase), followed immediately by `> **Agent Instruction:** ...` declaring the file as an LLM-facing API reference and routing agents to `<index_file>`.
* **Single-Module Layout (1 Published Artifact):** Fold `Artifact ID`, `JPMS Module` (when `module-info.java` or `Automatic-Module-Name` exists), and `Runtime Dependencies` directly into `Installation & Requirements`.
* **Multi-Module Layout (2+ Published Artifacts):** Replace single `Artifact ID` / `Runtime Dependencies` lines with a `Published Modules` table (`Artifact ID | Description | Runtime Dependencies`, adding a `JPMS Module` column when modules define `module-info.java` or `Automatic-Module-Name`) using published module metadata (`description`, `name`, `groupId`, `artifactId`, `version`, `license`) and include BOM dependency management if a BOM exists. If a published module overrides the root `groupId`, `version`, or `license`, display its full `groupId:artifactId:version` coordinate (and module license) in the `Published Modules` table.

````markdown
# <Library Name>

> <1-2 sentence summary from build file or verified from the codebase.>  
> **Agent Instruction:** LLM-facing API reference for `<Library Name>`. Use [API Package Index](<relative-path-to-index_file>) to locate packages and read only the `<package>.txt` files needed; avoid inspecting library source or bytecode unless debugging internals.

## Installation & Requirements
* **Root Package:** `<common_base_package>` *(compute the longest common package prefix across all exported public packages in `src/main/java` / `<module>/src/main/java`; omit this bullet if packages share no common prefix)*
* **Group ID:** `<groupId>`
* **Artifact ID:** `<artifactId>` *(in multi-module repos, use the Published Modules table instead)*
* **JPMS Module:** `<module.name>` *(include only when `module-info.java` or `Automatic-Module-Name` is present; in multi-module repos, include in the Published Modules table instead)*
* **Version:** `<version>`
* **Java Version:** Java `<java_release>`+
* **License:** [License Name] (`<SPDX-Identifier>`)
* **Runtime Dependencies:** [Runtime deps or "None (zero-dependency)"]

### Maven
```xml
<dependency>
  <groupId><groupId></groupId>
  <artifactId><artifactId></artifactId>
  <version><version></version>
</dependency>
```

### Gradle (Kotlin DSL)
```kotlin
implementation("<groupId>:<artifactId>:<version>")
```

### Gradle (Groovy DSL)
```groovy
implementation '<groupId>:<artifactId>:<version>'
```

## Choosing an API
[Concise guidance helping an agent pick the right artifact(s) and entry-point classes/packages.]

## Documentation
* [API Package Index](<relative-path-to-index_file>): Complete map of public packages and exported types.
* [README](<relative-path-to-README.md>): Human-oriented overview and quickstart. *(include if `README.md` exists at the repository root or is being generated alongside `<entry_file>` via [README Guide](readme.md))*
````

### B. `<index_file>` (Package Index)
Strictly focused on **code usage**. Omit Maven/Gradle snippets and build instructions.

````markdown
# <Library Name> API Package Index

> **Agent Instruction:** Read only the `<relative-package-dir>/<full.package.name>.txt` file(s) containing the types you need. Do not inspect library source code or bytecode unless deep debugging or writing custom subclasses.

## Package Relationships
[2-4 sentences explaining how packages (and modules, if multi-module) depend on or compose with each other.]

## Packages
* [com.example.core](<relative-package-dir>/com.example.core.txt): One-sentence package purpose. Public types: `Client`, `ClientBuilder`, `Client.Config`.
* [com.example.jackson](<relative-package-dir>/com.example.jackson.txt) (`<project>-jackson`): One-sentence package purpose. Public types: `JacksonCodec`.
````
*Rules for `<index_file>`:*
* `<relative-package-dir>` is the relative path from `<index_file>`'s parent directory to `<package_path>` (no leading `/`).
* Include `(`artifactId`)` after each link **only** in multi-module repositories.
* Every `public` top-level and nested type in that package must appear in `Public types:`.
* **Grouping for Large Projects (10+ Packages):** Group `## Packages` under `### <Sub-Domain or Module Name>` subheadings (using the module's build-file `<name>` or `artifactId` when available) so agents can scan large APIs quickly.

### C. `<package_path>/<full.package.name>.txt` (Package Reference)
Strictly focused on **code usage**. Omit Maven/Gradle XML/DSL snippets and build instructions.

* **Boilerplate Suppression:** Omit standard `java.lang.Object` methods (`equals`, `hashCode`, `toString`) unless they define custom behavioral contracts, and omit implicit `record` component accessors or `enum` `values()`/`valueOf()` unless explicitly overridden.
* **Package-Level Defaults:** When types in a package share uniform contracts (e.g., JSpecify `@NullMarked` in `package-info.java`, or all classes being immutable/thread-safe), state them once in `> **Package Defaults:**` at the top and omit redundant per-class `Thread Safety` / `Lifecycle & State` bullets unless a specific type deviates.
* **Large-Package Conciseness & Slicing (15+ Types or >200 Lines):** Keep each type summary to 1 sentence and each method description to 1 concise phrase (covering non-obvious nullability, edge cases, and exceptions only). Always separate every `## \`TypeName\`` block with a `---` horizontal rule and limit `## Verified Usage Examples` to 1–2 end-to-end snippets covering the primary entry points so [Reader Guide](reader.md) can slice sections cleanly.

````markdown
# <full.package.name>

> **Module:** `<artifactId>` *(include this line only in multi-module repositories)*  
> **Package Defaults:** Non-null by default (`@NullMarked`); immutable and thread-safe unless noted. *(include only when uniform contracts apply across the package)*  
> **Agent Instruction:** This document is self-contained for `<full.package.name>`. Do not inspect library source code or bytecode unless deep debugging or writing custom subclasses.

## Public Types
* `TypeName` (`class` | `interface` | `enum` | `record` | `@interface`)
* `Outer.Inner` (`record`)

---

## `TypeName`
[1-2 sentences on responsibility and when to instantiate/use it.]

* **Thread Safety:** [Include only if different from Package Defaults, or when no Package Defaults line is present]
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
