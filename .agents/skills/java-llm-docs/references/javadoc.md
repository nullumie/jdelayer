# Java Source Javadoc Guide

Use this guide alongside the active build-tool reference loaded in `SKILL.md` when writing, updating, or auditing `/** ... */` comments and `package-info.java` in Java source files.

## 1. Scope, Visibility & External Types
1. **Config & Exclusions:** Respect `"java-llm-docs.exclude_packages"` from `.agents/settings.json` if present (skip matching packages unless explicitly requested). Do **not** bootstrap or modify `.agents/settings.json` during Javadoc-only runs.
2. **Visibility & Java Type Boundaries:**
   * **JPMS (`module-info.java`):** Respect `exports` directives; prioritize exported packages unless asked to document internal packages. Never reference non-exported, `package-private`, or `private` types in `{@link}` or `@see`.
   * **Classes & Interfaces:** Document all `public` types, `public` constructors/static factories/methods/constants, and `protected` members of non-`final` `public` classes.
   * **Records (`record`):** Document domain invariants and components using `@param <component>` tags on the `record` header itself; skip documenting implicit accessor methods unless overridden with custom behavior.
   * **Sealed Types (`sealed`):** State whether callers may switch exhaustively over permitted subtypes and explain the role of each permitted branch.
   * **Functional Interfaces (`@FunctionalInterface`):** Document callback execution thread, blocking/re-entrancy constraints, and how thrown exceptions are handled or propagated.
   * **Enums (`enum`):** Document each `public` enum constant's distinct behavior or semantics, not just its name.
   * **Annotations (`@interface`):** Document target applicability, retention implications, and default values of annotation elements.
   * **Overrides (`@Override`):** Skip trivial `@Override` methods unless they narrow or add behavioral guarantees beyond the supertype contract—in which case start with `{@inheritDoc}` and include `@return` or `@throws` whenever the override adds new return conditions or exceptions.
3. **Package-Level Context:** When targeting a package or directory, read all `.java` files in that package (including `package-info.java` and matching `src/test/java` tests when behavior is non-obvious) before writing so terminology, JSpecify scope, and cross-references stay consistent.
4. **External & Third-Party Types:**
   * When a public signature, generic bound, exception, or snippet exposes a non-JDK third-party type, consult [Reader Guide](reader.md) to verify its exact contract, nullability, and exceptions (via `"java-llm-docs.dependencies"` in `.agents/settings.json` if configured, or the active build tool's `-sources.jar` fallback).
   * Never leak local workspace paths (`../...`, `.agents/...`) into Javadoc comments.

## 2. Core Java Contract & JSpecify Rules
* **Zero Hallucination:** Every stated precondition, default value, memory-visibility guarantee, side effect, and exception condition must be verified in `src/main/java` (or via [Reader Guide](reader.md) for external types).
* **First Sentence (Summary Fragment):**
  * Must be a concise, standalone summary sentence ending with a period (used in Javadoc summary tables).
  * Write method summaries in third-person declarative style (e.g., `"Returns the active frame rate."`—never `"Return..."` or `"This method returns..."`).
  * Write type summaries describing what an instance represents or does (e.g., `"Thread-safe rate limiter backed by a monotonic clock."`).
* **Contract Over Mechanics:** Document *what* the API guarantees, *when* to use it, edge cases, and state transitions—never narrate line-by-line implementation details.
* **Constructors & Static Factories:** State the initial lifecycle/state of the created instance (never generic filler like `"Constructor for Foo"`). For static factories, state whether a fresh instance is always returned or cached/shared instances may be reused.
* **JSpecify Nullability Conventions:**
  * Check the active nullness scope (`@NullMarked` on `package-info.java`, enclosing type, or method vs. `@NullUnmarked`).
  * Inside `@NullMarked` scope, omit redundant `"must not be null"` or `"never null"` boilerplate on non-null parameters/returns. Only document `@throws NullPointerException` if the implementation explicitly validates and throws it (e.g., via `Objects.requireNonNull`) as part of its contract.
  * Whenever `@Nullable` is present (on a parameter, return type, field, or type argument such as `List<@Nullable T>` or `? extends @Nullable T`), explicitly state what `null` represents or how it is handled. Keep type-use annotations directly adjacent to the type name (`@Nullable String`, `Map<String, @Nullable Value>`).
* **Concurrency, Re-entrancy & Memory Visibility:**
  * State whether types are immutable, unconditionally thread-safe, conditionally thread-safe (and what lock/confinement is required), or not thread-safe.
  * When an implementation enforces single-owner or non-reentrant execution, explicitly state both cross-thread concurrency and same-thread re-entrancy rules.
  * Mention `happens-before` / `volatile` publication guarantees or `InterruptedException` handling (whether the interrupt flag is restored or propagated) when relevant to callers.
* **Subclassing, Default Methods & Extension Hooks:**
  * For `protected` hooks on `abstract` or non-`final` classes, state the execution context for implementors—specifically which thread invokes the hook, whether it runs while holding an internal lock, and whether blocking or re-entrant calls back into the superclass are prohibited.
  * Use a `<p><b>Implementation Requirements:</b>` paragraph on `interface` `default` methods and template methods to separate required implementation behavior from general caller contracts (avoid custom JDK doclet tags such as `@implSpec`, `@implNote`, and `@apiNote`, which cause `googleJavaFormat` to fail).
* **Lifecycle, Resource Ownership & Exception Atomicity:**
  * For `AutoCloseable` / `Closeable` types, document idempotency of `close()`, whether closing interrupts/cancels in-flight work, and what post-close calls throw (e.g., `IllegalStateException`).
  * State whether failed operations leave object state unchanged (failure atomicity) when mutating stateful components.
* **Time, Units & Collections:**
  * Always specify time units (`nanoseconds`, `milliseconds`, `Duration`) and clock domains (`System.nanoTime()` monotonic elapsed time vs. `Instant` / `System.currentTimeMillis()` wall-clock time).
  * Specify whether returned collections/maps/arrays are unmodifiable views, live-backed views, snapshots, or defensive copies, and note ordering guarantees if deterministic.
* **Equality, Ordering & Serialization:**
  * Document custom `equals`/`hashCode` value-equality criteria, `Comparable#compareTo` ordering (including whether `compareTo(x) == 0` is consistent with `equals`), and `Serializable` constraints if implemented.

## 3. Canonical Javadoc Layout, Tag Order & Spotless (`googleJavaFormat` AOSP)
Use standard HTML5-compliant `/** ... */` Javadoc (never Markdown `///` comments, which `googleJavaFormat` does not format).

### Canonical Templates
* **Single-line shortcut** (use when a summary fits cleanly under 100 columns with no block tags):
```java
/** Default timeout in milliseconds. */
public static final long DEFAULT_TIMEOUT_MS = 5_000L;
```

* **Standard multi-paragraph & tagged layout:**
```java
/**
 * Single-sentence summary fragment ending with a period.
 *
 * <p>Optional second paragraph explaining behavioral contract, thread safety, lifecycle, or state
 * transitions. Keep sentences concise and let googleJavaFormat wrap at 100 columns.
 *
 * <p>Optional bulleted list when enumerating three or more distinct rules:
 *
 * <ul>
 *   <li>First rule or condition.
 *   <li>Second rule or condition.
 * </ul>
 *
 * <p><b>Implementation Requirements:</b> Normative requirements for subclasses or default-method
 * overrides, if applicable.
 *
 * @param <T> type parameter role and nullability bounds
 * @param paramName constraints, units, time domain, and {@code @Nullable} semantics
 * @return return value across normal and edge cases, including when {@code null} is returned
 * @throws SpecificException exact condition that triggers this exception
 * @see RelatedType
 * @see RelatedType#relatedMethod()
 */
```

### Standard Tag Order
Always write block tags in standard Javadoc order:
1. `@param <T>` — Document every type parameter on generic classes, interfaces, and methods (note if `<T extends @Nullable Object>` allows nullable type arguments).
2. `@param name` — Document every parameter (or `record` component) in declaration order. Omit repeating the parameter name; describe constraints, units, time domain, and `@Nullable` handling.
3. `@return` — Omit for `void` methods and constructors. Describe what is returned across normal and empty/edge cases, explaining when `null` is returned if annotated with `@Nullable`.
4. `@throws` — Document every checked exception and every explicitly thrown unchecked exception (`IllegalArgumentException`, `IllegalStateException`, `NullPointerException`, `UnsupportedOperationException`, `ArithmeticException`, etc.) with the exact trigger condition.
5. `@see` — Valid on types, members, constructors, and fields for closely related alternatives not already linked inline. Write bare references without `{...}` (e.g., `@see RelatedType`, `@see #localMember()`, `@see RelatedType#member()`, or `@see com.example.pkg`).
6. `@since` — Include only when the project already uses `@since` tags or the user specifies a version.
7. `@deprecated` — Explain why it is deprecated, whether `forRemoval = true` applies, and link the replacement with `{@link ...}`.

### `googleJavaFormat` (AOSP 4-space) & `doclint` Safe Conventions
* **Standard Tags Only:** Never use custom JDK doclet tags (`@implSpec`, `@implNote`, `@apiNote`). `googleJavaFormat`'s strict Javadoc parser rejects non-standard block tags and aborts formatting, and `doclint` flags them unless custom `-tag` options are configured. Use `<p><b>Implementation Requirements:</b>`, `<p><b>Implementation Note:</b>`, or `<p><b>API Note:</b>` prose sections instead.
* **Valid HTML5 / `doclint` Markup:** `googleJavaFormat` parses Javadoc HTML strictly and aborts formatting on malformed markup, while `javac`/`javadoc` `doclint` rejects invalid tags. Always escape `<`, `>`, and `&` outside `{@code ...}`, use `<p>` (never self-closing `<p/>` or raw `<br>`), and close container tags (`<ul>`/`</ul>`, `<pre>`/`</pre>`). Note: `<li>` items do not require closing `</li>` in HTML5 `doclint` (`googleJavaFormat` strips `</li>` automatically).
* **`{@code ...}`:** Use for Java keywords, `null`, `true`/`false`, parameter names, literal values, and short inline expressions (e.g., `{@code List<String>}`).
* **`{@link ...}` vs `{@linkplain ...}`:** Use `{@link Type#member(ParamType)}` on the **first mention** of an accessible type or member in a Javadoc block; use `{@code Type}` on subsequent mentions in the same block. Use `{@linkplain ...}` when linking with descriptive prose instead of code font.
* **Code Blocks:** Use `{@snippet : ... }` on Java 18+ (per the active build tool's Java release version) when the project already uses JEP 413 snippets; otherwise use `<pre>{@code ...}</pre>` with balanced tags.
* **Paragraphs & Reflow:** Separate paragraphs with a blank comment line followed by `<p>` (`* <p>Text...`). Do not manually wrap lines at 80 columns or add custom ASCII alignment—let `googleJavaFormat` (AOSP, 4-space indent, 100-column wrap) reflow the block.

## 4. `package-info.java` Structure
When creating or updating `package-info.java`:
1. Place the package Javadoc **immediately above** `@NullMarked` and the `package` declaration.
2. Start with a one-sentence summary of the package's responsibility, followed by 1–2 concise sentences explaining key entry-point types (`{@link ...}`) and package-wide defaults (`@NullMarked` nullability, immutability, or thread safety).

```java
/**
 * Core scheduling primitives for fixed-rate frame execution.
 *
 * <p>All types and members in this package are non-null by default ({@link NullMarked})
 * unless explicitly annotated with {@link Nullable}. Primary entry points are
 * {@link FrameScheduler} and {@link FrameConfig}.
 */
@NullMarked
package io.github.example.scheduler;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
```

## 5. Post-Edit Verification, Audit & LLM-Doc Sync Handoff
* **Spotless & `doclint` Verification:** After writing or updating Javadocs, run `mvn spotless:apply` or `./gradlew spotlessApply` (or `spotless:check` / `spotlessCheck` during read-only audits) if Spotless is configured, and run `mvn javadoc:javadoc` or `./gradlew javadoc` if configured to confirm zero `doclint` warnings or errors.
* **Javadoc Audit Checklist:** Check for missing coverage on `public` types/members, `record` headers, and `protected` members of non-`final` `public` classes; JSpecify drift (`null` behavior documented without `@Nullable`, `@Nullable` missing `null` semantics, or missing `@NullMarked` on `package-info.java`); `@param`/`@return`/`@throws` signature drift; missing lock/re-entrancy contracts on `protected` hooks and `@FunctionalInterface` callbacks; broken `{@link ...}` or `@see` targets; missing trailing periods on first sentences; non-standard block tags (`@implSpec`, `@implNote`, `@apiNote`), unescaped `<`/`>`/`&`, or invalid HTML tags (`<p/>`, `<br>`); and `@deprecated` tags missing a replacement pointer.
* **Post-Edit LLM-Doc Sync:** If `<entry_file>`, `<index_file>`, or `<package_path>/*.txt` exist in the repository after editing Javadocs, ask the user whether to sync LLM docs (and load [Maintainer Guide](maintainer.md) + [Writer Guide](writer.md) if confirmed or requested upfront).
