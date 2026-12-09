---
name: conventional-commits
description: Draft, validate, or amend Conventional Commit messages following this repository's types, scopes, 72-character subject limit, body rules, and [skip ci] eligibility guard. Trigger whenever preparing a git commit, writing a commit message, or reviewing staged changes for commit.
---

# Conventional Commit Guidelines

Generate accurate, concise Conventional Commit messages (`<type>: <imperative summary>` or `<type>(<scope>): <imperative summary>`) that respect this repository's CI rules.

## Path Resolution (`<llm-docs-paths>`)

Before evaluating scopes or CI rules, resolve `<llm-docs-paths>` (**strictly read-only**: never create, bootstrap, or modify `.agents/java-llm-docs.json` from this skill):
1. If `.agents/java-llm-docs.json` exists in the repository root and defines an `"llm_docs"` object, collect all path values inside `"llm_docs"` (`entry_file`, `index_file`, `package_path`).
2. Normalize each path by stripping leading `./` and matching directory paths recursively (e.g., `./docs/llm/package` -> `docs/llm/package/**`).
3. If `.agents/java-llm-docs.json` or `"llm_docs"` is absent, default `<llm-docs-paths>` to `llms.txt` and `docs/llm/**`.


---

## Non-Negotiable Rules

* **Subject Format:** `<type>[optional (<scope>)][optional !]: <imperative summary>`
  * Must be **72 characters or fewer total** (including `type`, `scope`, `!`, and ` [skip ci]` if appended).
  * Use imperative, present-tense mood (`add`, `fix`, `update`, `remove`—not `added` or `fixes`), lowercase first letter, and no trailing period.
* **Allowed Types:** `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `chore`, `style`.
* **Breaking Changes:** Append `!` before `:` (e.g., `feat!: ...` or `refactor(Client)!: ...`) for incompatible public API changes, and include a `BREAKING CHANGE:` footer/note in the body.
* **Scopes (Optional):**
  * `readme` -> isolated to `README.md`
  * `llm` -> isolated to `<llm-docs-paths>`
  * `agents` -> isolated to `AGENTS.md` or `.agents/**`
  * `ci` -> isolated to `.github/**`
  * `<ClassName>` or `<subpackage>` -> targeted changes to a specific Java type or package
  * Omit the scope when changes span multiple unrelated areas.
* **Body Rules:**
  * **Small, single-file changes:** Omit the body completely.
  * **Multi-file or complex changes:** Leave one blank line after the subject, then add concise bullet points (`- ...`) explaining *what* changed and *why*.
* **`[skip ci]` Eligibility Guard (Strict):**
  * **Blocklist (Takes Precedence):** **NEVER** append `[skip ci]` if **any** added, modified, renamed, or deleted file matches:
    * `src/**` or `*/src/**` (including Javadoc-only or comment-only `.java` edits, as linters and Javadoc tasks validate them)
    * `pom.xml` or `*/pom.xml`
    * `build.gradle`, `build.gradle.kts`, `settings.gradle`, `settings.gradle.kts`, or `gradle/**`
    * `licenses/**` or `licences/**`
    * `.mvn/**`
    * `.github/**`
  * **Allowlist:** Append ` [skip ci]` to the subject line **only** when **100%** of changed files avoid the Blocklist and match:
    * `**/*.md`
    * `<llm-docs-paths>`
    * `.agents/**`
    * `.gitignore`
    * Editor/IDE configs (`.idea/**`, `.vscode/**`, `.editorconfig`, `*.iml`)

---

## Execution Workflow

1. **Resolve & Inspect:**
   * Resolve `<llm-docs-paths>` from `.agents/java-llm-docs.json` (or defaults).
   * Run `git diff --cached --name-status` (plus `git status --porcelain` if reviewing unstaged/untracked files) to list all affected paths, and `git diff --cached` (or `git diff`) to inspect the changes.
2. **Select Type & Scope:**
   * Choose the primary `type` and optional `scope` from the diff.
   * If staged files mix unrelated concerns (e.g., a `src/` fix alongside an unrelated `README.md` edit), recommend splitting the commit or prioritize the code change `type`.
3. **Apply `[skip ci]` Guard:**
   * Verify all affected paths against the Blocklist first, then the Allowlist. Append ` [skip ci]` only if 100% qualify.
4. **Validate & Output:**
   * Confirm the complete subject line is `<= 72` characters (tighten phrasing if longer) and add a bulleted body only for multi-file or complex changes.
   * Output the final commit message (or run `git commit` if explicitly requested).

---

## Examples

* **Docs-only single file (skips CI):**
  `docs(llm): sync package reference with client changes [skip ci]`
* **Agents/skill update (skips CI):**
  `chore(agents): resolve llm-docs paths from .agents/java-llm-docs.json [skip ci]`
* **Javadoc-only edit in Java source (must NOT skip CI):**
  `docs(RetryPolicy): clarify interrupt behavior in Javadoc`
* **Multi-file feature (must NOT skip CI):**
  ```text
  feat(HttpClient): support configurable retry threshold

  - Add threshold parameter to builder methods
  - Validate non-negative bounds before constructing client
  - Add parameterized tests covering boundary values
  ```
