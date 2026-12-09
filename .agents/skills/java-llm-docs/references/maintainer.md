# Java LLM Docs Maintainer

Use this guide alongside the active build-tool reference loaded in `SKILL.md` when updating or syncing `.agents/java-llm-docs.json`, syncing docs with git changes, or auditing/auto-repairing existing docs for drift.

## 1. Config Management & Sync (`.agents/java-llm-docs.json`)
* **Build-File Sync (`Build Files` -> `.agents/java-llm-docs.json`):**
  * **Trigger:** Run whenever a root or child build file (`pom.xml`, `<module>/pom.xml`, `build.gradle(.kts)`, `settings.gradle(.kts)`) changes in a git diff, when explicitly asked to update/sync the config, or when repairing `CONFIG_DRIFT` after an audit.
  * **Action:**
    * Read `group_id`, `artifact_id`, `version`, `name`, `description`, and `license` from the root build file (using the active build-tool reference) and update `"project"`—filling in any missing fields (such as an omitted `name`, `description`, `build_tool`, or `license`) while preserving existing non-empty custom `"description"` values and local `"license"` file paths (e.g., `./licences/lgpl3.txt`).
    * For multi-module builds: if `"project.modules"` is omitted, populate it from all published child build files; if `"project.modules"` already exists, update existing entries (`name`, `description`, `group_id`, `artifact_id`, `version`), fill in any missing fields on existing entries, remove deleted modules, and **ask the user before adding newly discovered published submodules** (so the allowlist isn't bypassed silently).
    * Preserve `"project.exclude_packages"` and `"llm_docs.*"` (do not auto-populate `"llm_docs.dependencies"` from Maven/Gradle build files).
  * **Propagate:** If `"project"` or `"project.modules"` metadata changed, regenerate `<entry_file>` (and `<index_file>` if module names/artifacts changed).
* **Direct User Config Updates:**
  * **Trigger:** User asks to add/remove an external LLM-documented dependency under `"llm_docs.dependencies"`, change output paths under `"llm_docs"`, or add/remove/update `"project"` (`exclude_packages`, `modules`, etc.) in `.agents/java-llm-docs.json`.
  * **Action:** Validate the schema (`project.{name,description,build_tool,group_id,artifact_id,version,license,exclude_packages,modules}`, `llm_docs.{entry_file,index_file,package_path,dependencies}`, `llm_docs.dependencies.<pkg>.{name,entry_file}`). Create `"llm_docs.dependencies"` lazily when adding the first entry, remove `"llm_docs.dependencies"` entirely if all entries are removed, and regenerate affected docs (pruning `<package_path>/<pkg>.txt` for any removed module) if paths, exclusions, or project/module metadata changed.

## 2. Git-Diff Sync Workflow
1. **Collect Changes:** Run `git status --porcelain` and `git diff --name-status HEAD` (or `git diff --name-status <range>` if a branch/commit range was specified).
2. **Map Diffs to Targets:**
   * **Build files modified (`pom.xml`, `build.gradle`, `build.gradle.kts`, `settings.gradle(.kts)`):** Run **Build-File Sync** above, then flag `<entry_file>` (and `<index_file>` if modules changed) for metadata/dependency review.
   * **`**/module-info.java` modified:** Flag newly exported packages for creation and unexported packages for deletion.
   * **`**/src/main/java/**/*.java` modified, added, or deleted:** Verify the enclosing module is documented (included in `"project.modules"` if configured, or published per the build file) and the package is not matched by `"project.exclude_packages"`. Extract the full Java package name after `src/main/java/` and add to the deduplicated target set.
   * **`**/src/test/java/**/*.java` only:** Update docs only if tests reveal new edge cases or behavioral contracts; otherwise exit cleanly.
3. **Sync:** Summarize impacted targets, run [Writer Guide](writer.md) on each target package (removing `<package_path>/<pkg>.txt` if a package was deleted, unexported, or excluded), reconcile `<index_file>`, and update `<entry_file>` if needed.

## 3. Audit & Auto-Repair Workflow
Scan `.agents/java-llm-docs.json`, build files, and all documented/published modules, grouping findings by severity:
* **`CONFIG_DRIFT`:** Root `"project"` or any `"project.modules.<key>"` entry (`name`, `group_id`, `artifact_id`, `version`) in `.agents/java-llm-docs.json` does not match its corresponding build file, or lists a module that no longer exists in the repository. (Omitted `"llm_docs.dependencies"` is valid and not drift.)
* **`MISSING`:** Exported public package in a documented module's `src/main/java` (not in `project.exclude_packages`) lacks `<package_path>/<pkg>.txt`.
* **`ORPHANED`:** `<package_path>/<pkg>.txt` exists for a deleted, unexported, excluded (`project.exclude_packages`), or undocumented/removed module package.
* **`DRIFT` / `METADATA_DRIFT`:** Signatures, `sealed` permits, exceptions, coordinates, Java version, or runtime dependencies in docs do not match `src/main/java` (or `<module>/src/main/java`) or the build file.
* **`LINT`:** Forbidden Maven/Gradle XML/DSL inside `<index_file>` or `<package_path>/*.txt`, local workspace paths (`../`, `./licences/...`, `.agents/...`), cross-package Markdown links, split packages across documented modules, oversized `<package_path>/*.txt` files (>200 lines) missing `---` separators between `## \`TypeName\`` sections, or configured `"llm_docs.dependencies"` entries in `.agents/java-llm-docs.json` whose `entry_file` is missing or does not exist on disk (warning that the reader will fall back to `-sources.jar`).

**Reporting & Repair Behavior:**
* If zero issues are found, emit `PASS: All LLM docs match the public API.`
* **Read-Only Audit (Default):** If the user asked to *audit*, *check*, *lint*, or *verify* without requesting fixes, do **not** modify files—list the findings and ask whether to repair them.
* **Auto-Repair Mode:** If the user asked to *audit and fix*, *verify and repair*, or *heal* docs, list the detected findings and immediately repair all flagged targets (running Config Sync and [Writer Guide](writer.md), and pruning `ORPHANED` files—note that missing `"llm_docs.dependencies"` paths are reported as warnings and not auto-deleted since they may exist on other machines).
