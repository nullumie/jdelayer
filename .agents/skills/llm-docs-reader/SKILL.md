---
name: llm-docs-reader
description: Read, resolve, and navigate LLM-facing API documentation (llms.txt, index.txt, and package reference files) for the current project or external libraries configured in .skill-config.json, with Maven -sources.jar fallback for unlisted dependencies. Trigger when asked to understand the current project via its LLM docs, when reading a direct doc path, or when writing/debugging code that uses external libraries.
---

# LLM Documentation Reader

Read and navigate LLM-facing API documentation (`llms.txt`, `index.txt`, and `<package>.txt` files) to retrieve verified architecture overviews, signatures, types, lifecycle contracts, and usage examples.

## Configuration & Resolution

Before reading documentation, check `.skill-config.json` at the repository root (if present) for `"llm-docs"`:
* **`"llm-docs.maintainer.entry_file"`**: Entry point for the current repository's own docs (default: `./llms.txt`).
* **`"llm-docs.reader"`**: Object mapping external root Java `package` prefixes (`"<com.example.library>"`) to `{ "entry_file": "...", "name": "..." }` (`name` is optional).

### Resolving the Target Documentation
Locate the API reference using the first matching rule below:

1. **Direct Path:** If the user or context specifies a direct path to an `llms.txt`, `index.txt`, or `<package>.txt` file, read that file directly.
2. **Current Project Overview:** If the user asks what the current project does or asks to inspect/summarize the current repo via its LLM docs, resolve `"llm-docs.maintainer.entry_file"` (defaulting to `./llms.txt`).
3. **Package Prefix Match (Configured):** Match the target Java package or imported class against the keys in `"llm-docs.reader"` using **longest-prefix matching** (e.g., `<com.example.library>.subpkg.Client` matches `"<com.example.library>"`). Resolve its `entry_file` relative to the repository root.
4. **Library Name Match (Configured):** If the user mentions a library name matching a `"name"` field in `"llm-docs.reader"` (case-insensitive, e.g., `"<LibraryName>"`), resolve its `entry_file` and scope navigation strictly to that entry's root package key.
5. **Unlisted External Dependency (`-sources.jar` Fallback):** If a non-JDK third-party package (excluding `java.*` / `javax.*`) is **not** configured under `"llm-docs.reader"`, do **not** search the workspace for source repositories. Instead, resolve the dependency's `<version>` from `pom.xml` (or `mvn dependency:list` if managed by a parent POM or BOM), locate `<artifactId>-<version>-sources.jar` in `~/.m2/repository/`, and read the target `.java` file directly from the archive (e.g., via `unzip -p` or `jar` without extracting files into the workspace)—falling back to `javap -cp <binary-jar> <fqcn>` only if `-sources.jar` is absent.

---

## Navigation & Reading Workflow (For Documented Libraries)

Follow strict progressive disclosure so you load **only** the minimum context required:

1. **Read the Entry Point (`<entry_file>`):**
   * Read the resolved `llms.txt` to understand the project's purpose, artifact coordinates, module layout, and locate the link to the API Package Index (`index.txt`).
   * *Note:* If a direct path to `index.txt` or a `<package>.txt` file was provided, skip directly to step 2 or 3.
2. **Read the Package Index (`index.txt`):**
   * Resolve the `index.txt` path relative to `<entry_file>`'s parent directory.
   * Read `index.txt` to understand package relationships and map target Java types or subpackages to their exact `<package>.txt` path.
   * *Current Project Overview Shortcut:* If the user only asked for a high-level summary of the current project, stop after `llms.txt` and `index.txt` unless they ask about a specific package or class.
3. **Load Only the Needed Package File (`<package>.txt`):**
   * Resolve the target `<package>.txt` path relative to `index.txt`'s parent directory.
   * **Load only the specific package file(s) containing the types you need.** Never bulk-load unrelated package files in a repository.
   * Cross-check constructor signatures, method parameters, nullability, checked/unchecked exceptions, thread-safety rules, and verified usage examples before answering or writing code.

---

## Non-Negotiable Constraints

* **Strict Package Scope (Configured Libraries):** For libraries listed under `"llm-docs.reader"`, only load documentation for packages matching that configured root package key (or an explicitly provided file path).
* **Strictly Read-Only & Stale-Doc Fallback:** Never modify or generate documentation files in this skill. Trust `llms.txt` and `<package>.txt` first—do **not** inspect external source code by default. However, if you detect clear documentation drift (e.g., a documented signature causes a compile error, a referenced type/method is missing, or behavior contradicts compiler/runtime feedback), fall back to reading the target symbol in the external repo's `src/main/java` (or its `-sources.jar` in `~/.m2`) and notify the user that the LLM docs appear out of date and should be updated.
* **Verify Path Existence:** If a configured `entry_file` or target `<package>.txt` path does not exist on disk, report the missing path clearly to the user before falling back to `-sources.jar`.
* **Strict Signature Fidelity:** Use exact class names, method signatures, generic bounds, and exception handling from the docs or `-sources.jar` when generating or refactoring caller code.
