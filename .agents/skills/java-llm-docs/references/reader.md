# Java LLM Docs Reader

Use this guide alongside the active build-tool reference loaded in `SKILL.md` when reading documentation for the current project or external Java dependencies.

## 1. Progressive Disclosure Workflow
1. **Direct Path:** If given an explicit path to `llms.txt`, `index.txt`, or `<package>.txt`, read it directly.
2. **Current Project Overview:** Read `<entry_file>` from `"java-llm-docs.entry_file"` in `.agents/settings.json` (default: `llms.txt`), then `<index_file>` to map packages. Stop here if only a high-level summary was requested.
3. **Configured External Dependencies (`"java-llm-docs.dependencies"`):**
   * If `"java-llm-docs.dependencies"` is omitted or empty, skip directly to **Step 4**.
   * Match the imported package or class against `"java-llm-docs.dependencies"` keys using **longest-prefix matching** (or case-insensitive `"name"` match). If unmatched, skip to **Step 4**.
   * Resolve `entry_file` **relative to the current repository root**. If `entry_file` is omitted or missing on disk, notify the user briefly and fall back to **Step 4**.
   * Otherwise, resolve the `index.txt` link **relative to `entry_file`'s parent directory**, and `<package>.txt` **relative to `index_file`'s parent directory**.
   * Load **only** the `<package>.txt` file(s) containing the needed types. Never bulk-load unrelated package files.
   * **Section-Level Slicing (Large Package Files):** If a target `<package>.txt` exceeds ~200 lines, search for `## \`<TypeName>\`` and read only that type's section (from its `##` heading to the next `---` separator, plus relevant `## Verified Usage Examples` if needed). Only read sibling type sections in the same file if required by method parameters or return types.
4. **Unlisted or Missing Third-Party Dependency (Sources Fallback):**
   * For non-JDK third-party packages (`java.*` / `javax.*` excluded) not resolved in **Step 3**, do **not** search the workspace.
   * Follow the `-sources.jar` lookup steps in the active build-tool reference.

## 2. Reader Constraints
* **Strictly Read-Only:** Never modify docs or `.agents/settings.json` while acting as a reader.
* **Strict Package Scope:** For libraries configured under `"java-llm-docs.dependencies"`, only read packages under that library's registered root package prefix.
* **Stale-Doc Detection:** Trust the LLM docs first. If a documented signature fails compilation or contradicts runtime behavior, verify against `src/main/java` (or `<module>/src/main/java`) or `-sources.jar` and alert the user that the docs appear out of date.
