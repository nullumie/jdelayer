# Java LLM Docs Maintainer

Use this guide alongside the active build-tool reference loaded in `SKILL.md` when updating `.agents/settings.json`, syncing docs with git or build changes, or auditing/auto-repairing existing docs for drift.

## 1. Config Management (`.agents/settings.json`)
* **Trigger:** User asks to add/remove an external LLM-documented dependency under `"java-llm-docs.dependencies"`, update `"java-llm-docs.exclude_packages"`, or change output paths under `"java-llm-docs"`.
* **Action:** Validate the `"java-llm-docs"` schema (`java-llm-docs.{entry_file,index_file,package_path,exclude_packages,dependencies}`, `java-llm-docs.dependencies.<pkg>.{name,entry_file}`). Perform a **read-merge-write** update on `.agents/settings.json` so any sibling top-level keys belonging to other skills are preserved untouched. Create optional fields (`"dependencies"`, `"exclude_packages"`) lazily when configured, remove them if emptied, and regenerate affected docs (pruning `<package_path>/<pkg>.txt` for any newly excluded package) if paths or exclusions changed. Do not add project coordinates, module allowlists, or Maven/Gradle dependencies to `.agents/settings.json`.

## 2. Git-Diff & Build-File Sync Workflow
1. **Collect Changes:** Run `git status --porcelain` and `git diff --name-status HEAD` (or `git diff --name-status <range>` if a branch/commit range was specified).
2. **Map Diffs to Targets:**
   * **`.agents/settings.json` modified:** If `"java-llm-docs.exclude_packages"` or output paths (`entry_file`, `index_file`, `package_path`) changed, prune `<package_path>/<pkg>.txt` for newly excluded packages, reconcile `<index_file>` / `<entry_file>`, and update `README.md` (`## Documentation` / snippets) via [README Guide](readme.md) if `README.md` exists.
   * **Build files modified (`pom.xml`, `<module>/pom.xml`, `build.gradle`, `build.gradle.kts`, `settings.gradle(.kts)`):** Flag `<entry_file>` (and `<index_file>` if published submodules changed) to refresh coordinates, versions, `Automatic-Module-Name` entries, runtime dependencies, or module listings directly from the build files, prune `<package_path>/<pkg>.txt` for any deleted or unpublished submodule, and flag `README.md` (if present) to refresh coordinates/versions/JPMS/modules via [README Guide](readme.md).
   * **`**/module-info.java` modified:** Flag newly exported packages for creation and unexported packages for deletion, and flag `<entry_file>` and `README.md` (if present) to refresh JPMS module names or `requires`/`opens`/`uses` usage when the `module` declaration or exported surface changed.
   * **`**/src/main/java/**/*.java` modified, added, or deleted:** Verify the enclosing module is published per the build file and the package is not matched by `"java-llm-docs.exclude_packages"`. Extract the full Java package name after `src/main/java/` and add to the deduplicated target set. Also check whether `README.md` (if present) references any changed or deleted APIs.
   * **`**/src/test/java/**/*.java` only:** Update docs only if tests reveal new edge cases or behavioral contracts; otherwise exit cleanly.
3. **Sync:** Summarize impacted targets, run [Writer Guide](writer.md) on each target package (removing `<package_path>/<pkg>.txt` if a package was deleted, unexported, or excluded), reconcile `<index_file>`, update `<entry_file>` if needed, and update `README.md` via [README Guide](readme.md) if impacted.

## 3. Audit & Auto-Repair Workflow
Scan `"java-llm-docs"` in `.agents/settings.json`, build files, and all published modules, grouping findings by severity:
* **`MISSING`:** Exported public package in a published module's `src/main/java` (not in `java-llm-docs.exclude_packages`) lacks `<package_path>/<pkg>.txt`.
* **`ORPHANED`:** `<package_path>/<pkg>.txt` exists for a deleted, unexported, excluded (`java-llm-docs.exclude_packages`), or unpublished/removed module package.
* **`DRIFT` / `METADATA_DRIFT`:** Signatures, `sealed` permits, exceptions, coordinates, Java version, JPMS module names (`module-info.java` / `Automatic-Module-Name`), module listings, or runtime dependencies in docs do not match `src/main/java` (or `<module>/src/main/java`) or the build files.
* **`LINT`:** Missing `> **Agent Instruction:**` header in `<entry_file>`, `<index_file>`, or `<package_path>/*.txt`; forbidden Maven/Gradle XML/DSL inside `<index_file>` or `<package_path>/*.txt`; local workspace paths (`../`, `./licences/...`, `.agents/...`); cross-package Markdown links; split packages across published modules; oversized `<package_path>/*.txt` files (>200 lines) missing `---` separators between `## \`TypeName\`` sections; or configured `"java-llm-docs.dependencies"` entries in `.agents/settings.json` whose `entry_file` is missing or does not exist on disk (warning that the reader will fall back to `-sources.jar`).
* **`README` Audit (when `README.md` exists):** Run the audit checklist in [README Guide](readme.md) (`VERSION_DRIFT`, `METADATA_DRIFT`, `BROKEN_EXAMPLE`, `BROKEN_LINK`, `MISSING_DOC_LINK`, `FORMAT_DRIFT`) alongside the LLM doc checks.

**Reporting & Repair Behavior:**
* If zero issues are found, emit `PASS: All LLM docs match the public API.` (plus `PASS: README.md is accurate and up to date.` when `README.md` was audited).
* **Read-Only Audit (Default):** If the user asked to *audit*, *check*, *lint*, or *verify* without requesting fixes, do **not** modify files—list the findings and ask whether to repair them.
* **Auto-Repair Mode:** If the user asked to *audit and fix*, *verify and repair*, or *heal* docs, list the detected findings and immediately repair all flagged targets (running [Writer Guide](writer.md), updating `README.md` via [README Guide](readme.md) if flagged, and pruning `ORPHANED` files—note that missing `"java-llm-docs.dependencies"` paths are reported as warnings and not auto-deleted since they may exist on other machines).
