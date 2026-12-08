---
name: conventional-commits
description: Draft, validate, or amend Conventional Commit messages following this repository's types, scopes, 72-character subject limit, body rules, and [skip ci] eligibility guard. Trigger whenever preparing a git commit, writing a commit message, or reviewing staged changes for commit.
---

# Conventional Commit Guidelines

Generate accurate, concise Conventional Commit messages (`<type>: <imperative summary>` or `<type>(<scope>): <imperative summary>`) that respect this repository's CI rules.

## Non-Negotiable Rules
* **Subject Format:** `<type>[optional (<scope>)][optional !]: <imperative summary>`
  * Must be **under 72 characters total** (including `type`, `scope`, `!`, and `[skip ci]` if appended).
  * Use imperative, present-tense mood (e.g., `add`, `fix`, `update`, `remove`—not `added` or `fixes`), lowercase first letter, and no trailing period.
* **Allowed Types:** `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `chore`, `style`.
* **Breaking Changes:** Append `!` before `:` (e.g., `feat!: ...` or `refactor(Client)!: ...`) when introducing an incompatible public API change, and include a `BREAKING CHANGE:` note in the body.
* **Scopes (Optional):**
  * `readme` -> changes isolated to `README.md`
  * `llm` -> changes isolated to `docs/llm/**` or `llms.txt`
  * `agents` -> changes isolated to `AGENTS.md` or `.agents/**`
  * `ci` -> changes isolated to `.github/**`
  * `<ClassName>` or `<subpackage>` -> targeted changes to a specific Java type or package
  * Omit the scope when changes span multiple unrelated areas.
* **Body Rules:**
  * **Small, single-file changes:** Omit the body completely.
  * **Multi-file or complex changes:** Leave one blank line after the subject, then add concise bullet points (`- ...`) explaining *what* changed and *why*.
* **`[skip ci]` Eligibility Guard (Strict):**
  * **Append `[skip ci]`** to the end of the subject line **only** when **100%** of changed files in the commit match:
    * `*.md`
    * `docs/llm/**`
    * `llms.txt`
    * `.agents/**`
    * `.gitignore`
    * Editor/IDE config files (`.idea/**`, `.vscode/**`, `.editorconfig`, `*.iml`)
  * **NEVER append `[skip ci]`** if **any** added, modified, renamed, or deleted file resides under:
    * `src/**` (even Javadoc-only or comment-only `.java` edits, because Spotless and `javadoc:javadoc` validate them)
    * `pom.xml`
    * `licenses/**`
    * `.mvn/**`
    * `.github/**`

---

## Execution Workflow

1. **Inspect Staged & Working Tree Changes:**
   * Run `git diff --cached --name-status` (or `git status --porcelain` if nothing is staged yet) to get the complete list of affected paths.
   * Run `git diff --cached` (or `git diff`) to understand the intent and scope of the changes.
2. **Determine Type & Scope:**
   * Pick the primary Conventional Commit `type` and optional `scope` based on the diff.
   * If staged files mix unrelated concerns (e.g., a bug fix in `src/` plus an unrelated `README.md` update), suggest splitting them into separate commits or prioritize the code change `type`.
3. **Evaluate `[skip ci]` Eligibility:**
   * Check every path from Step 1 against the **Blocklist** and **Allowlist**.
   * If even one file is outside the allowlist (or matches `src/**`, `pom.xml`, `licenses/**`, `.mvn/**`, `.github/**`), omit `[skip ci]`.
   * If every single file matches the allowlist, append ` [skip ci]` to the subject line.
4. **Verify Length & Format:**
   * Count the characters of the complete subject line (including ` [skip ci]`) and verify `length < 72`. If 72 or longer, tighten the summary phrasing.
   * Add a concise bulleted body (`- ...`) only if the commit spans multiple files or requires explaining *why*.
5. **Output or Commit:**
   * Present the final commit message clearly (or execute `git commit` if the user explicitly asked you to commit).

---

## Examples

* **Docs-only single file (skips CI):**
  `docs(llm): sync package reference with client changes [skip ci]`
* **Agents/skill update (skips CI):**
  `chore(agents): extract junit-tests and commit skills [skip ci]`
* **Javadoc-only edit in Java source (must NOT skip CI):**
  `docs(RetryPolicy): clarify interrupt behavior in Javadoc`
* **Multi-file feature (must NOT skip CI):**
  ```text
  feat(HttpClient): support configurable retry threshold

  - Add threshold parameter to builder methods
  - Validate non-negative bounds before constructing client
  - Add parameterized tests covering boundary values
  ```
