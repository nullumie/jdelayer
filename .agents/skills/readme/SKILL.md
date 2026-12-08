---
name: readme
description: Write, update, or audit README.md for human developers integrating this Java Maven library. Trigger when asked to create/update README.md, sync README installation versions or code examples after API/pom.xml changes, or audit README accuracy.
---

# README Maintenance (Java Maven Library)

Maintain a clear, accurate, scannable `README.md` for **human developers** evaluating and integrating this library.

## Non-Negotiable Constraints
* **Human-Developer Lens:** Focus on quick evaluation, installation, and idiomatic usage. Do not dump exhaustive API references or multi-paragraph AI agent tutorials.
* **Published Modules Only:** For multi-module reactors, inspect root `pom.xml` `<modules>` and child `pom.xml` files. Exclude non-published modules (e.g., benchmarks, samples, internal test harnesses, or `<maven.deploy.skip>true</maven.deploy.skip>`).
* **Source & Metadata Truth:** Every dependency coordinate (`groupId`, `artifactId`, `version`), Java version (`<maven.compiler.release>`), license, and code snippet must match `pom.xml` and `src/main/java` / `src/test/java` (or `<module>/src/main/java` and `<module>/src/test/java`).
* **No Fabricated URLs:** Never invent external documentation URLs (e.g., `javadoc.io` or GitHub Pages) unless explicitly configured in `pom.xml` or already present in `README.md`.
* **Compilable Examples:** Every Java snippet in `README.md` must use real public types, exact method signatures, and valid imports—never pseudo-code or unverified methods.
* **Standardized Documentation & License Sections:**
  * Always format `## Documentation` using the exact template bullet (`**LLM / AI Agent Docs:** ...`) plus any discovered human-facing guides (excluding `LICENSE.md`, `README.md`, `AGENTS.md`, `docs/llm/**`, and self-links to the repository URL).
  * Always format `## License` at the bottom of the file as `Licensed under the [<License Name>](LICENSE.md).` matching `<licenses><license><name>` in `pom.xml`.
* **Surgical Edits:** When updating an existing `README.md`, preserve existing badges, custom phrasing, and overall structure across all other sections—modifying only impacted sections while enforcing the standardized `## Documentation` and `## License` formats.

---

## Execution Modes

Select the workflow below based on how the user invoked the skill:
* **Write / Update Mode:** User asks to create `README.md` or update specific sections (e.g., new feature example, version bump, new submodule, requirements change) -> Run **Write Workflow**.
* **Audit Mode:** User asks to audit, verify, or check `README.md` for stale versions, broken links, or outdated snippets -> Run **Audit Workflow** (read-only report unless asked to auto-fix).

---

### Write Workflow

1. **Inspect Project Metadata, Code & Existing Docs:**
   * Read `AGENTS.md` (for the repository layout) and root `pom.xml` (`<name>`, `<description>`, `groupId`, `artifactId`, `version`, `<modules>`, `<maven.compiler.release>`, `<licenses>`, `<url>`, `<scm>`).
   * If `<modules>` is present, read each published `<module>/pom.xml` (plus any `<packaging>pom</packaging>` BOM module) to count published artifacts and map `artifactId`s and purposes.
   * Discover existing human-facing documentation by checking root `*.md` files (`CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`) and non-LLM files under `docs/` (excluding `docs/llm/**`).
   * Read `src/main/java` and `src/test/java` (across published modules) for primary entry-point classes and idiomatic usage patterns.
   * If `README.md` already exists, read it completely to preserve existing badges, tone, and structure.
2. **Draft or Update Sections:**
   * Use **Variant A (Single-Module)** when there is no `<modules>` section or only 1 published artifact.
   * Use **Variant B (Multi-Module)** when there are 2+ published artifacts.
   * For existing READMEs, update only the impacted sections while enforcing the standardized `## Documentation` and `## License` formats.
3. **Verify Accuracy:**
   * Confirm all `<version>` tags and `artifactId`s in Maven/Gradle snippets match `pom.xml`.
   * Cross-check every class name, method call, exception, and `try-with-resources` usage in code blocks against `src/main/java`.
   * Verify all relative file links (`LICENSE.md`, `docs/llm/index.txt`, `llms.txt`, and discovered guides) resolve to real files in the repository.

---

### Audit Workflow (Read-Only Check)

1. **Metadata, Module & Version Check:** Compare `groupId`, `artifactId`(s), `version`, Java version, and license name in `README.md` against root and published child `pom.xml` files. Flag missing modules or stale versions (`VERSION_DRIFT` / `METADATA_DRIFT`).
2. **Code Snippet Verification:** Inspect every ` ```java ` block in `README.md` against `src/main/java` across published modules to verify that all referenced types, packages, method signatures, and checked exceptions exist and match (`BROKEN_EXAMPLE`).
3. **Link & Standardized Section Check:** Verify relative Markdown links (including `LICENSE.md`) point to existing repo files (`BROKEN_LINK`), verify `## Documentation` and `## License` match the standardized formats without self-links (`FORMAT_DRIFT`), and check if newly added guides in `AGENTS.md` or `docs/` (excluding `docs/llm/**`) should be linked (`MISSING_DOC_LINK`).
4. **Emit Report:** Group findings by category (`VERSION_DRIFT`, `METADATA_DRIFT`, `BROKEN_EXAMPLE`, `BROKEN_LINK`, `FORMAT_DRIFT`, `MISSING_DOC_LINK`) or report `PASS: README.md is accurate and up to date.`

---

## Recommended `README.md` Structure

### Variant A: Single-Module Repository (No `<modules>` or 1 Published Artifact)

```markdown
# <Project Name>

[Optional Badges: Maven Central, CI Build, License]

[1-2 sentence value proposition explaining what the library does and when to use it.]

## Features
* [Concise bullet highlighting key capability or design guarantee]
* [Concise bullet highlighting concurrency, zero-dependency, or performance traits]

## Requirements
* Java `<maven.compiler.release>` or later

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
[Short, realistic, self-contained Java example showing the primary happy-path workflow.]

```java
// Working Java snippet verified against src/test/java
```

## Usage & Key Concepts
[Brief subsections covering main APIs, configuration options, or lifecycle/cancellation semantics—keep concise.]

## Documentation
* **LLM / AI Agent Docs:** [`llms.txt`](llms.txt) and [`docs/llm/index.txt`](docs/llm/index.txt) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage.
* [Any discovered human-facing guides in root or docs/ (excluding docs/llm/)]

## License
Licensed under the [<License Name>](LICENSE.md).
```

### Variant B: Multi-Module Repository (2+ Published Artifacts)

```markdown
# <Project Name>

[Optional Badges: Maven Central, CI Build, License]

[1-2 sentence value proposition explaining what the library suite does and when to use it.]

## Features
* [Concise bullet highlighting key capability or modular architecture]
* [Concise bullet highlighting concurrency, zero-dependency core, or performance traits]

## Requirements
* Java `<maven.compiler.release>` or later

## Modules

| Artifact ID | Description |
| :--- | :--- |
| `<project>-bom` *(if present)* | Maven BOM for aligning dependency versions across modules |
| `<project>-core` | Core APIs and default implementations |
| `<project>-<ext>` | Optional integration or extension module |

## Installation

### Maven
```xml
<!-- Optional BOM (if published) -->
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
[Short, realistic, self-contained Java example using the core module.]

```java
// Working Java snippet verified against <core-module>/src/test/java
```

## Usage & Extensions
[Brief subsections covering core concepts and how optional extension modules plug in.]

## Documentation
* **LLM / AI Agent Docs:** [`llms.txt`](llms.txt) and [`docs/llm/index.txt`](docs/llm/index.txt) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage.
* [Any discovered human-facing guides in root or docs/ (excluding docs/llm/)]

## License
Licensed under the [<License Name>](LICENSE.md).
```
