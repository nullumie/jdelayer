# Human-Facing README Guide (`README.md`)

Use this guide alongside the active build-tool reference loaded in `SKILL.md` when creating, updating, syncing, or auditing `README.md` for **human developers** evaluating and integrating this Java library.

## 1. Scope & Non-Negotiable Constraints
* **Read-Only Config:** Use `<entry_file>`, `<index_file>`, `<package_path>`, and `exclude_packages` already resolved in `SKILL.md` §1. Never create or modify `.agents/settings.json` during `README.md` runs.
* **Human-Developer Lens:** Focus on quick evaluation, installation, and idiomatic usage. Never dump exhaustive API tables or multi-paragraph AI agent tutorials (that belongs in `<entry_file>` / `<index_file>`).
* **Published Modules & Metadata Truth:** Rely on the active build-tool reference (`maven.md` or `gradle.md`) for published modules, BOMs, coordinates (`groupId`, `artifactId`, `version`), Java release version, runtime dependencies, and license metadata (matching `LICENSE.md`, `LICENSE`, or `licences/**`/`licenses/**` at the repository root).
* **Compilable, Non-Excluded Examples:** Every Java snippet in `README.md` must use real, exported public types (respecting JPMS `module-info.java` and `"java-llm-docs.exclude_packages"`), exact method signatures, and valid imports verified against `src/main/java` and `src/test/java`—never pseudo-code or unverified methods.
* **No Fabricated URLs:** Never invent external documentation URLs (e.g., `javadoc.io` or GitHub Pages) unless explicitly configured in the build file or already present in `README.md`.
* **Surgical Edits:** When updating an existing `README.md`, preserve existing badges, custom phrasing, and overall structure across untouched sections—modifying only impacted sections while enforcing the standardized `## Documentation` and `## License` formats.

## 2. Standardized `## Documentation` & `## License` Rules
* **`## Documentation`:**
  * Include `* **LLM / AI Agent Docs:** [\`<entry_file>\`](<entry_file>) and [\`<index_file>\`](<index_file>) ...` **only if those files exist on disk** (linking whichever exist, using repo-relative paths without leading `./`).
  * List discovered human-facing guides (`CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, and non-LLM guides under `docs/`), strictly excluding `<license_file>`, `README.md`, `AGENTS.md`, `.agents/**`, `<entry_file>`, `<index_file>`, `<package_path>/**`, and repository self-links.
* **`## License`:**
  * Format at the bottom of `README.md` as `Licensed under the [<License Name>](<license_file>).` matching the repository license file and build-file license metadata.

## 3. Execution Workflows

### A. Write / Update Workflow
1. **Inspect Context:** Read `AGENTS.md` (if present), existing `README.md` completely (to preserve style/badges), `<entry_file>` / `<index_file>` (if present, for entry-point overview), and `src/main/java` / `src/test/java` for verified code examples. Discover human-facing guides in the root and `docs/`.
2. **Draft or Update:** Use **Variant A** for 1 published artifact, or **Variant B** for 2+ artifacts (displaying full `groupId:artifactId:version` coordinates in `## Modules` if any submodule overrides root coordinates). Update only impacted sections while enforcing standardized `## Documentation` and `## License` formats.
3. **Verify:** Confirm coordinates/versions match the build files, verify Java snippets against `src/main/java`, and ensure all relative links resolve to real files on disk.

### B. Audit & Auto-Repair Workflow
Check `README.md` against build files, `src/main/java`, and disk paths, grouping findings by severity:
* **`VERSION_DRIFT` / `METADATA_DRIFT`:** `groupId`, `artifactId`(s), `version`, BOM coordinates, Java release version, or license in `README.md` does not match the build files or license file.
* **`BROKEN_EXAMPLE`:** Java code block uses non-existent/renamed types or signatures, unexported types, or packages excluded by `"java-llm-docs.exclude_packages"`.
* **`BROKEN_LINK` / `MISSING_DOC_LINK`:** Relative link points to a missing file, or an existing human guide (`CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, `docs/*.md`) or existing LLM doc (`<entry_file>`, `<index_file>`) is omitted from `## Documentation`.
* **`FORMAT_DRIFT`:** `## Documentation` or `## License` deviates from the standardized structure, or fabricated external URLs appear.

**Reporting & Repair Behavior:**
* If zero issues are found, emit `PASS: README.md is accurate and up to date.`
* **Read-Only Audit (Default):** List findings by severity and ask whether to fix them.
* **Auto-Repair Mode:** List findings and immediately update `README.md` using surgical edits.

## 4. Recommended `README.md` Templates

### Variant A: Single-Module Repository
````markdown
# <Project Name>

[Optional Badges: Maven Central, CI Build, License]

[1-2 sentence value proposition from the build-file description or codebase explaining what the library does and when to use it.]

## Features
* [Key capability or design guarantee]
* [Concurrency, zero-dependency, or performance trait]

## Requirements
* Java `<java_release>` or later

## Installation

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

## Quick Start
[Short, self-contained Java example showing the primary happy-path workflow.]

```java
// Working Java snippet verified against src/test/java
```

## Usage & Key Concepts
[Concise subsections covering main APIs, configuration options, or lifecycle/cancellation semantics.]

## Documentation
* **LLM / AI Agent Docs:** [`<entry_file>`](<entry_file>) and [`<index_file>`](<index_file>) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage. *(include only if these files exist on disk)*
* [Discovered human-facing guides in root or docs/ (excluding LLM doc paths)]

## License
Licensed under the [<License Name>](<license_file>).
````

### Variant B: Multi-Module Repository
````markdown
# <Project Name>

[Optional Badges: Maven Central, CI Build, License]

[1-2 sentence value proposition from the build-file description or codebase explaining what the library suite does and when to use it.]

## Features
* [Key capability or modular architecture]
* [Concurrency, zero-dependency core, or performance trait]

## Requirements
* Java `<java_release>` or later

## Modules

| Artifact ID | Description |
| :--- | :--- |
| `<project>-bom` *(if present)* | Maven BOM for aligning dependency versions across modules |
| `<project>-core` | Core APIs and default implementations |
| `<project>-<ext>` | Optional integration or extension module |

## Installation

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

## Quick Start
[Short, self-contained Java example using the core module.]

```java
// Working Java snippet verified against <core-module>/src/test/java
```

## Usage & Extensions
[Concise subsections covering core concepts and how optional extension modules plug in.]

## Documentation
* **LLM / AI Agent Docs:** [`<entry_file>`](<entry_file>) and [`<index_file>`](<index_file>) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage. *(include only if these files exist on disk)*
* [Discovered human-facing guides in root or docs/ (excluding LLM doc paths)]

## License
Licensed under the [<License Name>](<license_file>).
````
