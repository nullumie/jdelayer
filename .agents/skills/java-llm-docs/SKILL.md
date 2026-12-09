---
name: java-llm-docs
description: Read, write, sync, or audit LLM-facing API documentation (llms.txt, index.txt, and package reference files) and manage or sync .agents/java-llm-docs.json with Maven/Gradle build files across Java projects. Trigger when asked to understand a project or external dependency via LLM docs, generate/update package docs, update or sync .agents/java-llm-docs.json, sync docs with git/build changes, or audit/auto-repair docs for drift.
---

# Java LLM Documentation (`java-llm-docs`)

Read, generate, sync, and audit self-contained LLM-facing API documentation (`<entry_file>`, `<index_file>`, and `<package_path>/*.txt`) across any Maven or Gradle Java project, optionally configured via `.agents/java-llm-docs.json`.

## 1. Configuration Resolution, Detection & Bootstrap

Before running any workflow, check for `.agents/java-llm-docs.json` at the current repository root:

* **Auto-Detect Build Tool:** Determine `<build_tool>` from `"project.build_tool"` if configured; otherwise detect from root build files (`pom.xml` -> `"maven"`, `build.gradle` or `build.gradle.kts` -> `"gradle"`).
* **Missing Config Behavior:**
  * **When Reading / Consuming Docs:** Do **not** create or modify `.agents/java-llm-docs.json`. Use default paths (`llms.txt`, `docs/llm/index.txt`, `docs/llm/package`) and the active build-tool reference for `-sources.jar` dependency lookups.
  * **When Writing / Syncing Docs:** Automatically bootstrap `.agents/java-llm-docs.json` from the root (and published child, if multi-module) build files with top-level `"project"` and `"llm_docs"` (`entry_file: "./llms.txt"`, `index_file: "./docs/llm/index.txt"`, `package_path: "./docs/llm/package"`) before proceeding.
* **Path Resolution Rule:** Resolve all configured file paths (`llm_docs.entry_file`, `llm_docs.index_file`, `llm_docs.package_path`, `llm_docs.dependencies.*.entry_file`, `project.license`, and `project.modules.*.license`) **relative to the current repository root** (never relative to `.agents/`). Strip leading `./` when formatting Markdown links.

Read the top-level sections from `.agents/java-llm-docs.json`:
* **Project Metadata & Scope (`"project"`):**
  * Read `name`, `description`, `build_tool`, `group_id`, `artifact_id`, `version`, `license`, optional `exclude_packages` (glob patterns such as `["*.internal.*", "*.spi.*"]`), and optional `modules` (`<module-key>: { name, description, group_id, artifact_id, version, license }`), falling back to the detected root/child build files for any omitted fields.
  * **Module Allowlist & Matching:** When `"project.modules"` is present, treat its keys as the authoritative allowlist of documented modules—matching `<module-key>` to the submodule's directory path (e.g., `"core"` -> `core/` or `modules/core/`) or its `artifact_id`. When `"project.modules"` is omitted, discover published modules from the build files.
  * If `license` (at root or module level) points to a local file path (e.g., `./licences/lgpl3.txt`), read its header to resolve the License Name and SPDX identifier, but never output the local path in generated docs.
* **LLM Docs Output & External Dependencies (`"llm_docs"`):**
  * **`<entry_file>`**: Root entry-point file (`llm_docs.entry_file`, default: `llms.txt`)
  * **`<index_file>`**: Package index file (`llm_docs.index_file`, default: `docs/llm/index.txt`)
  * **`<package_path>`**: Directory storing `<package_path>/<full.package.name>.txt` (`llm_docs.package_path`, default: `docs/llm/package`)
  * **`dependencies`** *(optional, omitted by default)*: Object mapping external Java package prefixes (`"com.example.lib"`) to `{ "entry_file": "...", "name": "..." }` when local LLM docs exist for those libraries (distinct from Maven/Gradle build-file runtime dependencies).

## 2. Role & Build-Tool Routing

Load **only** the reference files needed for the user's intent and detected `<build_tool>`:

1. **Build-Tool Reference (Always load matching tool):**
   * If `<build_tool>` is `"maven"`, read [Maven Rules](references/maven.md).
   * If `<build_tool>` is `"gradle"`, read [Gradle Rules](references/gradle.md).
2. **Role Reference (Load based on user request):**
   * **Reading / Consuming Docs** *(explaining the current project, looking up signatures, or resolving external dependencies)* -> Read [Reader Guide](references/reader.md).
   * **Writing / Generating Docs** *(documenting a module, package, or class from scratch or updating signatures)* -> Read [Writer Guide](references/writer.md).
   * **Maintaining / Config Editing / Syncing / Auditing** *(updating or syncing `.agents/java-llm-docs.json`, syncing docs with `git diff`, or auditing/auto-repairing drift)* -> Read [Maintainer Guide](references/maintainer.md) (and [Writer Guide](references/writer.md) when writing or repairing files).

## 3. Global Non-Negotiable Constraints
* **Consumer-Only Lens:** Generated docs are strictly for external callers—never include build/test commands, internal `impl` details, contributor setup, or local workspace paths (`../`, `./licences/...`, `.agents/...`).
* **Zero Hallucination:** Every signature, default value, exception, and behavior must be verified in `src/main/java` and `src/test/java` (or `<module>/src/main/java` and `<module>/src/test/java`).
* **Visibility Boundaries:** Document `public` types and `public`/`protected` members of non-`final` public types. Flatten inherited `public` methods from package-private superclasses. Respect JPMS `module-info.java` `exports`, `"project.exclude_packages"`, and `"project.modules"`.
* **Cross-Package References:** Never add Markdown links between `<package_path>/*.txt` files or duplicate another package's API—use plain or fully qualified Java class names.
