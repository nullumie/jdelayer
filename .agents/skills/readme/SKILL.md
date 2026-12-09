---
name: readme
description: Write, update, or audit README.md for human developers integrating this Java library (Maven or Gradle). Trigger when asked to create/update README.md, sync README installation versions or code examples after API/build changes, or audit README accuracy.
---

# README Maintenance (Java Library)

Maintain a clear, accurate, scannable `README.md` for **human developers** evaluating and integrating this library.

## Configuration Resolution (`.agents/java-llm-docs.json`)

Before inspecting or auditing `README.md`, check `.agents/java-llm-docs.json` at the repository root (**strictly read-only**: never create or modify `.agents/java-llm-docs.json` from this skill):
* **Project Metadata (`"project"`):** Read `name`, `description`, `build_tool` (auto-detecting `pom.xml` -> `"maven"` or `build.gradle(.kts)` -> `"gradle"` if omitted), `group_id`, `artifact_id`, `version`, `license` (default: `LICENSE.md` or `LICENSE`), and optional `modules` (`<module-key>: { name, description, group_id, artifact_id, version, license }`). Fall back to root/child build files for any omitted fields.
* **LLM Doc Paths (`"llm_docs"`):** Read `entry_file` (default: `llms.txt`), `index_file` (default: `docs/llm/index.txt`), and `package_path` (default: `docs/llm/package`). Strip leading `./` when formatting Markdown links and exclude these paths when scanning for human-facing guides.

## Non-Negotiable Constraints
* **Human-Developer Lens:** Focus on quick evaluation, installation, and idiomatic usage. Do not dump exhaustive API references or multi-paragraph AI agent tutorials.
* **Documented / Published Modules Only:** If `"project.modules"` is configured in `.agents/java-llm-docs.json`, treat its keys as the authoritative module list; otherwise inspect `pom.xml` `<modules>` (excluding `<maven.deploy.skip>true</maven.deploy.skip>`) or `settings.gradle(.kts)` (including only `maven-publish` library subprojects).
* **Source & Metadata Truth:** Every dependency coordinate (`group_id`, `artifact_id`, `version`), Java version, license, and code snippet must match `.agents/java-llm-docs.json`, the active build files, and `src/main/java` / `src/test/java` (or `<module>/src/main/java` and `<module>/src/test/java`).
* **No Fabricated URLs:** Never invent external documentation URLs (e.g., `javadoc.io` or GitHub Pages) unless explicitly configured in the build file or already present in `README.md`.
* **Compilable Examples:** Every Java snippet in `README.md` must use real public types, exact method signatures, and valid imports—never pseudo-code or unverified methods.
* **Standardized Documentation & License Sections:**
  * Format `## Documentation` using `**LLM / AI Agent Docs:** [\`<entry_file>\`](<entry_file>) and [\`<index_file>\`](<index_file>) ...` plus discovered human-facing guides (excluding `<license_file>`, `README.md`, `AGENTS.md`, `.agents/**`, `<entry_file>`, `<index_file>`, `<package_path>/**`, and repository self-links).
  * Format `## License` at the bottom as `Licensed under the [<License Name>](<license_file>).` matching `"project.license"` (or `LICENSE.md` / `LICENSE` and build-file license metadata).
* **Surgical Edits:** When updating an existing `README.md`, preserve existing badges, custom phrasing, and overall structure across all other sections—modifying only impacted sections while enforcing the standardized `## Documentation` and `## License` formats.

## Execution Modes
* **Write / Update Mode:** Create `README.md` or update specific sections -> Run **Write Workflow**.
* **Audit Mode:** Audit, verify, or check `README.md` for drift or broken links -> Run **Audit Workflow** (read-only unless asked to auto-fix).

### Write Workflow
1. **Inspect Metadata & Code:** Read `.agents/java-llm-docs.json`, `AGENTS.md`, and root/child build files (`pom.xml` or `build.gradle(.kts)` / `settings.gradle(.kts)`). Discover human-facing guides (`CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, and non-LLM files under `docs/`). Read `src/main/java`, `src/test/java`, and `<entry_file>` / `<index_file>` for entry points. Read existing `README.md` completely to preserve style.
2. **Draft or Update:** Use **Variant A** for 1 published/documented artifact, or **Variant B** for 2+ artifacts. Update only impacted sections while enforcing standardized `## Documentation` and `## License` formats.
3. **Verify:** Confirm coordinates/versions match `.agents/java-llm-docs.json` and build files, verify Java snippets against `src/main/java`, and ensure all relative links resolve to real files.

### Audit Workflow (Read-Only Check)
1. **Metadata & Version Check:** Compare `group_id`, `artifact_id`(s), `version`, Java version, and license in `README.md` against `.agents/java-llm-docs.json` and build files (`VERSION_DRIFT` / `METADATA_DRIFT`).
2. **Code Snippet Check:** Verify every `java` code block against `src/main/java` (`BROKEN_EXAMPLE`).
3. **Link & Format Check:** Verify relative links (`BROKEN_LINK`), check `## Documentation` and `## License` formatting (`FORMAT_DRIFT`), and flag unlinked human guides in `AGENTS.md` or `docs/` (`MISSING_DOC_LINK`).
4. **Emit Report:** Group findings by severity or output `PASS: README.md is accurate and up to date.`

## Recommended `README.md` Structure

### Variant A: Single-Module Repository
````markdown
# <Project Name>

[Optional Badges: Maven Central, CI Build, License]

[1-2 sentence value proposition from project.description explaining what the library does and when to use it.]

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
* **LLM / AI Agent Docs:** [`<entry_file>`](<entry_file>) and [`<index_file>`](<index_file>) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage.
* [Discovered human-facing guides in root or docs/ (excluding LLM doc paths)]

## License
Licensed under the [<License Name>](<license_file>).
````

### Variant B: Multi-Module Repository
````markdown
# <Project Name>

[Optional Badges: Maven Central, CI Build, License]

[1-2 sentence value proposition from project.description explaining what the library suite does and when to use it.]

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
* **LLM / AI Agent Docs:** [`<entry_file>`](<entry_file>) and [`<index_file>`](<index_file>) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage.
* [Discovered human-facing guides in root or docs/ (excluding LLM doc paths)]

## License
Licensed under the [<License Name>](<license_file>).
````
