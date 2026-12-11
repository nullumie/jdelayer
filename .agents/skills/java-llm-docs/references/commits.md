# Conventional Commit Guide

Use this guide when drafting, validating, or amending git commit messages (`<type>: <imperative summary>` or `<type>(<scope>): <imperative summary>`), or preparing commits after code and documentation updates.

## 1. Path Resolution & Read-Only Config
* **Read-Only Config:** Use `<entry_file>`, `<index_file>`, and `<package_path>` already resolved in `SKILL.md` §1 (defaulting per key to `llms.txt`, `docs/llm/index.txt`, and `docs/llm/package`). Never create, bootstrap, or modify `.agents/settings.json` during commit workflows.
* **Normalized `<llm-docs-paths>`:** Strip any leading `./` from `<entry_file>`, `<index_file>`, and `<package_path>`, and append `/**` to `<package_path>` (e.g., `./docs/llm/package` -> `docs/llm/package/**`).

## 2. Non-Negotiable Commit Rules
* **Subject Format:** `<type>[optional (<scope>)][optional !]: <imperative summary>`
  * Must be **72 characters or fewer total** (including `type`, `scope`, `!`, and ` [skip ci]` if appended).
  * Use imperative, present-tense mood (`add`, `fix`, `update`, `remove`—never `added` or `fixes`), lowercase first letter, and no trailing period.
* **Allowed Types:** `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `chore`, `style`.
* **Breaking Changes:** Append `!` before `:` (e.g., `feat!: ...` or `refactor(Client)!: ...`) for incompatible public API changes, and include a `BREAKING CHANGE:` footer/note in the body.
* **Scopes (Optional):**
  * `readme` -> isolated to `README.md`
  * `llm` -> isolated to `<llm-docs-paths>` files
  * `docs` -> combined documentation updates spanning `README.md` and `<llm-docs-paths>`
  * `agents` -> isolated to `AGENTS.md` or `.agents/**` (including `.agents/settings.json`)
  * `ci` -> isolated to `.github/**`
  * `<ClassName>` or `<subpackage>` -> targeted changes (including Javadoc-only edits) to a specific Java type or package
  * Omit the scope when changes span multiple unrelated areas.
* **Body Rules:**
  * **Small, single-file changes:** Omit the body completely.
  * **Multi-file or complex changes:** Leave one blank line after the subject, then add concise bullet points (`- ...`) explaining *what* changed and *why*.

## 3. `[skip ci]` Eligibility Guard (Strict)
* Check **both** source and destination paths for renamed files (`R*`).
* **Blocklist (Takes Precedence):** **NEVER** append `[skip ci]` if **any** added, modified, renamed, or deleted file matches:
  * `src/**` or `*/src/**` (including Javadoc-only or comment-only `.java` edits, as Spotless and `doclint` validate them in CI)
  * `pom.xml` or `*/pom.xml`
  * `build.gradle`, `build.gradle.kts`, `settings.gradle`, `settings.gradle.kts`, `gradle/**`, or `*/gradle/**`
  * `gradlew`, `gradlew.bat`, `mvnw`, or `mvnw.cmd`
  * `licenses/**` or `licences/**`
  * `.mvn/**`
  * `.github/**`
* **Allowlist:** Append ` [skip ci]` to the subject line **only** when **100%** of changed files avoid the Blocklist and match:
  * `**/*.md`
  * `<llm-docs-paths>`
  * `.agents/**`
  * `.gitignore`
  * Editor/IDE configs (`.idea/**`, `.vscode/**`, `.editorconfig`, `*.iml`)

## 4. Execution Workflow
1. **Inspect Changes:** Run `git diff --cached --name-status` (plus `git status --porcelain` if reviewing unstaged/untracked files) to list all affected paths, and `git diff --cached` (or `git diff`) to inspect the diff.
2. **Select Type & Scope:** Choose the primary `type` and optional `scope`. If staged files mix unrelated concerns (e.g., a `src/` bug fix alongside an unrelated `README.md` edit), recommend splitting the commit or prioritize the code change `type`.
3. **Apply `[skip ci]` Guard:** Check all affected paths (including both sides of renames) against the Blocklist first, then the Allowlist. Append ` [skip ci]` only if 100% qualify.
4. **Validate & Output:** Verify the full subject line is `<= 72` characters (tighten wording if longer), include a bulleted body only for multi-file or complex changes, and output the commit message (or run `git commit` if explicitly requested).

## 5. Examples
* **LLM docs-only single file (skips CI):**
  `docs(llm): sync package reference with client changes [skip ci]`
* **Combined README + LLM docs update (skips CI):**
  `docs(docs): update installation version and API index [skip ci]`
* **Agents/skill update (skips CI):**
  `chore(agents): consolidate documentation references in java-llm-docs [skip ci]`
* **Javadoc-only edit in Java source (must NOT skip CI):**
  `docs(RetryPolicy): clarify interrupt behavior in Javadoc`
* **Multi-file feature (must NOT skip CI):**
  ```text
  feat(HttpClient): support configurable retry threshold

  - Add threshold parameter to builder methods
  - Validate non-negative bounds before constructing client
  - Add parameterized tests covering boundary values
  ```
