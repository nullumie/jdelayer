---
name: java-llm-docs
description: Read, write, sync, or audit LLM-facing API documentation (llms.txt, index.txt, and package reference files) and manage or sync .agents/settings.json with Maven/Gradle build files across Java projects. Trigger when asked to understand a project or external dependency via LLM docs, generate/update package docs, update or sync .agents/settings.json, sync docs with git/build changes, or audit/auto-repair docs for drift.
---

# Java LLM Documentation (`java-llm-docs`)

Read, generate, sync, and audit self-contained LLM-facing API documentation (`<entry_file>`, `<index_file>`, and `<package_path>/*.txt`) across any Maven or Gradle Java project, optionally configured via `"java-llm-docs"` in `.agents/settings.json`.

## 1. Configuration Resolution, Detection & Bootstrap

Before running any workflow, inspect the repository root:

* **Auto-Detect Build Tool:** Detect `<build_tool>` directly from root build files (`pom.xml` -> `"maven"`, `build.gradle` or `build.gradle.kts` -> `"gradle"`).
* **Project & Module Metadata:** Read all project coordinates, metadata (`name`, `description`, `groupId`, `artifactId`, `version`, `license`), Java version, runtime dependencies, and published submodules directly from the root (and published child, if multi-module) build files using the active build-tool reference.
* **Missing Config Behavior (`.agents/settings.json`):**
  * **When Reading / Consuming Docs:** Do **not** create or modify `.agents/settings.json`. Use default paths (`llms.txt`, `docs/llm/index.txt`, `docs/llm/package`) and the active build-tool reference for `-sources.jar` dependency lookups.
  * **When Writing / Syncing Docs:** If `.agents/settings.json` does not exist or lacks a `"java-llm-docs"` key, automatically bootstrap `"java-llm-docs"` (`entry_file: "./llms.txt"`, `index_file: "./docs/llm/index.txt"`, `package_path: "./docs/llm/package"`) into `.agents/settings.json` using a **read-merge-write** update (preserving any existing top-level keys in `.agents/settings.json`) before proceeding.
* **Path Resolution Rule:** Resolve all configured file paths (`java-llm-docs.entry_file`, `java-llm-docs.index_file`, `java-llm-docs.package_path`, and `java-llm-docs.dependencies.*.entry_file`) **relative to the current repository root** (never relative to `.agents/`). Strip leading `./` when formatting Markdown links.

Read the `"java-llm-docs"` section from `.agents/settings.json`:
* **`<entry_file>`**: Root entry-point file (`java-llm-docs.entry_file`, default: `llms.txt`)
* **`<index_file>`**: Package index file (`java-llm-docs.index_file`, default: `docs/llm/index.txt`)
* **`<package_path>`**: Directory storing `<package_path>/<full.package.name>.txt` (`java-llm-docs.package_path`, default: `docs/llm/package`)
* **`exclude_packages`** *(optional, omitted by default)*: Array of package glob patterns to exclude from documentation (e.g., `["*.internal.*", "*.spi.*"]`).
* **`dependencies`** *(optional, omitted by default)*: Object mapping external Java package prefixes (`"com.example.lib"`) to `{ "entry_file": "...", "name": "..." }` when local LLM docs exist for those libraries (distinct from Maven/Gradle build-file runtime dependencies).

## 2. Role & Build-Tool Routing

Load **only** the reference files needed for the user's intent and detected `<build_tool>`:

1. **Build-Tool Reference (Always load matching tool):**
   * If `<build_tool>` is `"maven"`, read [Maven Rules](references/maven.md).
   * If `<build_tool>` is `"gradle"`, read [Gradle Rules](references/gradle.md).
2. **Role Reference (Load based on user request):**
   * **Reading / Consuming Docs** *(explaining the current project, looking up signatures, or resolving external dependencies)* -> Read [Reader Guide](references/reader.md).
   * **Writing / Generating Docs** *(documenting a module, package, or class from scratch or updating signatures)* -> Read [Writer Guide](references/writer.md).
   * **Maintaining / Config Editing / Syncing / Auditing** *(updating `.agents/settings.json`, syncing docs with `git diff`, or auditing/auto-repairing drift)* -> Read [Maintainer Guide](references/maintainer.md) (and [Writer Guide](references/writer.md) when writing or repairing files).

## 3. Global Non-Negotiable Constraints
* **Consumer-Only Lens:** Generated docs are strictly for external callers—never include build/test commands, internal `impl` details, contributor setup, or local workspace paths (`../`, `./licences/...`, `.agents/...`).
* **Zero Hallucination:** Every signature, default value, exception, and behavior must be verified in `src/main/java` and `src/test/java` (or `<module>/src/main/java` and `<module>/src/test/java`).
* **Visibility Boundaries:** Document `public` types and `public`/`protected` members of non-`final` public types. Flatten inherited `public` methods from package-private superclasses. Respect JPMS `module-info.java` `exports` and `"java-llm-docs.exclude_packages"`.
* **Cross-Package References:** Never add Markdown links between `<package_path>/*.txt` files or duplicate another package's API—use plain or fully qualified Java class names.
