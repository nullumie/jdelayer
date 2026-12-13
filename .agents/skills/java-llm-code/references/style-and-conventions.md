# Java Code Style & Conventions

## 1. Public API Hierarchy (`Interface` -> `Abstract<Interface>` -> `Concrete`)

For behavioral public APIs, follow a three-tier skeletal implementation hierarchy:

1. **Contract (`interface`):** Define the public API contract as an `interface` (e.g., `FrameRateLimiter`).
2. **Skeletal Base (`public abstract class Abstract<Interface>`):** Provide an abstract base class implementing the interface (e.g., `AbstractFrameRateLimiter`).
   * Centralize **all** shared state, synchronization/lifecycle invariants, null/precondition validation, and logic common to all implementations inside `Abstract<Interface>`—never duplicate shared logic across concrete subclasses.
   * Mark template/shared methods in `Abstract<Interface>` as `final` so subclasses cannot break base invariants, and expose narrow `protected abstract` hooks named `on<Event>(...)` (e.g., `onSync(...)`, `onReset(...)`, `onExecute(...)`) for variant behavior.
3. **Concrete Implementations (`public final class ...`):** Extend `Abstract<Interface>`, mark concrete classes `final`, and implement only the specialized `on<Event>(...)` hooks required by each variant.

*(Note: Pure immutable data carriers/value objects may use `record` directly without an abstract base.)*

## 2. Strict Class Member Ordering

Always organize members inside classes, interfaces, enums, and records in this exact top-to-bottom order (use standard Java default visibility with no modifier and never add `/* package-private */` comments):

1. **Nested types** (`class`, `interface`, `record`, `enum`) — *Exception: If a nested type references any constant from its enclosing type, declare all constants used by the nested type at the very top of the enclosing type (above the nested types) so they are initialized and visible before the nested type definition.*
2. **`private static final` constants**
3. **`protected static final` constants**
4. **Default `static final` constants**
5. **`public static final` constants**
6. **`private` instance fields**
7. **`protected` instance fields**
8. **Default instance fields**
9. **`public` instance fields**
10. **Constructors** (`public` -> default -> `protected` -> `private`)
11. **`public` instance methods**
12. **Default instance methods**
13. **`protected` instance methods**
14. **`private` instance methods**
15. **`public static` methods**
16. **Default `static` methods**
17. **`protected static` methods**
18. **`private static` methods**

*(Symmetry rule: Data [constants & fields] flows `private` -> `protected` -> default -> `public`; behavior [constructors, instance methods, static methods] flows `public` -> default -> `protected` -> `private`.)*

## 3. `final` Keyword Rules

* **Constants (`static final`):** Always declare constants `static final`.
* **Instance Fields:** Declare instance fields `final` whenever they do not change after initialization (set at declaration or in the constructor).
* **Classes:** Default to `final` classes unless inheritance is explicitly part of the design (`abstract` or `sealed`).
* **Instance Methods (`public` / `protected`):** Declare `public` and `protected` instance methods `final` on non-`final` classes (including shared template methods on `Abstract<Interface>`) whenever subclasses must not override them. Omit redundant `final` on methods in `final` classes, `interface` methods, `private` methods, or `static` methods.
* **Parameters & Local Variables:** **Never** use `final` on method/constructor parameters or local variables.

## 4. Control Flow & Braces

* **Single-Line `if` Statements:** Omit braces `{ ... }` on single-line `if` statements **only** when the body is a single `continue`, `break`, or `return` statement (e.g., `if (cancelled) return;`).
* **All Other `if` Statements:** Always use braces `{ ... }` for multi-line `if` bodies, `if`/`else` chains, or any statement other than `continue`, `break`, or `return`.
* **Guard Clauses:** Prefer early `return` / `continue` / `break` guard clauses over deeply nested `if`/`else` blocks.
## 5. Nullability, Validation & State Guards

* **Public Boundary Null Checks:** Every `public` constructor (including `record` compact constructors and interface `default` methods) and `public` method must check every **non-null reference parameter** (skip primitives and `@Nullable` parameters) using `Objects.requireNonNull`:
  * In constructors: `this.field = Objects.requireNonNull(param, NULL_<PARAM>_MSG);` (or `param = Objects.requireNonNull(param, NULL_<PARAM>_MSG);` in a `record` compact constructor).
  * In methods: `Type validatedParam = Objects.requireNonNull(param, NULL_<PARAM>_MSG);` and use `validatedParam` afterward.
  * Define every message constant as `private static final String NULL_<PARAM>_MSG = "<param> must not be null";` at the top of the class (unless delegated to a shared `<Domain>Utils` helper class).
* **Shared Validation & Guard Helpers (`<Domain>Utils`):**
  * When identical validation, guard rules, or domain helpers are shared across multiple classes in a package, centralize them in a non-instantiable `final` default-visibility `<Domain>Utils` class (`private` constructor) instead of duplicating `validate...`, `ensure...`, and message constants across classes.
  * Inside `<Domain>Utils`, expose `static` `validate<Var>(...)` / `ensure<Something>(...)` methods (default or `public` visibility as needed) backed by `private static final String` constants following the exact same conventions.
  * **Caller Static Imports:** Callers must invoke shared helper methods via `import static` (never `DomainUtils.validateX(...)`). Use single-member `import static pkg.DomainUtils.validateX;` when importing **1–2** methods from the helper, and switch to `import static pkg.DomainUtils.*;` when importing **more than 2** (`3+`) methods from the same helper class.
* **Value Validation Helpers (`validate<Var>(...)`):**
  * Extract argument/value checks into `private static Type validate<Var>(Type var)` (or `private` instance method if inspecting instance bounds) that throws directly on invalid input and returns the validated value so callers assign directly (`this.field = validate<Var>(var);` or `Type validatedVar = validate<Var>(var);`). Do **not** pass error messages into `validate<Var>(...)`.
* **State & Invariant Guards (`ensure<Something>(...)`):**
  * Extract state, lifecycle, ownership, or multi-condition invariant checks into `void` methods named `ensure<Something>(...)` (with zero or more parameters; `private` instance method when checking instance state, or `private static` when checking passed arguments/state).
  * `ensure<Something>(...)` never returns a value (`void`), never takes an error message parameter, and throws directly on failure.
* **Standard Exception Selection:**
  * Check sibling classes in the target package first and reuse existing domain exception types when they match the failure condition.
  * Otherwise use standard JDK exceptions consistently:
    * `NullPointerException` (via `Objects.requireNonNull`) for null arguments
    * `IllegalArgumentException` for invalid argument values or ranges
    * `IndexOutOfBoundsException` for out-of-range indices or offsets
    * `IllegalStateException` for invalid lifecycle, closed, or reentrant object state
    * `UnsupportedOperationException` for unsupported optional operations
* **Static vs. Dynamic Exception Messages:**
  * **Static messages:** Store as `private static final String` constants at the top of the class and pass them directly when constructing exceptions.
  * **Dynamic messages:** Format runtime values inline inside the failure branch when instantiating the exception (so string concatenation only occurs on failure). Extract a `private static String format<Something>Msg(...)` helper only when the exact same dynamic message is reused in multiple places.

### Canonical Validation & State Guard Structure

    public final class RateConfig {
        private static final String NULL_UNIT_MSG = "unit must not be null";
        private static final String ZERO_INTERVAL_MSG = "interval must not be zero";
        private static final String CLOSED_MSG = "config is already closed";

        private final long interval;
        private final TimeUnit unit;
        private boolean closed;

        public RateConfig(long interval, TimeUnit unit) {
            this.unit = Objects.requireNonNull(unit, NULL_UNIT_MSG);
            this.interval = validateInterval(interval);
        }

        public Duration toDuration(ChronoUnit targetUnit) {
            ChronoUnit validatedTargetUnit = Objects.requireNonNull(targetUnit, NULL_UNIT_MSG);
            ensureNotClosed();
            return Duration.of(interval, validatedTargetUnit);
        }

        private void ensureNotClosed() {
            if (closed) {
                throw new IllegalStateException(CLOSED_MSG);
            }
        }

        private static long validateInterval(long interval) {
            if (interval == 0L) {
                throw new IllegalArgumentException(ZERO_INTERVAL_MSG);
            }
            if (interval < 0L) {
                throw new IllegalArgumentException("interval must be positive, got: " + interval);
            }
            return interval;
        }
    }

## 6. Conditional JSpecify Nullability (When `<uses_jspecify>` Is True)

* **Compile-Only / Provided Scope:** Never introduce runtime dependencies on JSpecify classes; keep annotations strictly in source signatures.
* **Package Default (`@NullMarked`):** Ensure new or modified packages declare `@NullMarked` in `package-info.java` so unannotated types are non-null by default (unless the package intentionally uses `@NullUnmarked`).
* **Type-Use Placement:** Place `@Nullable` immediately before the simple type name:
  * Parameters & returns: `@Nullable String name`, `public @Nullable Result poll()`
  * Generics & arrays: `List<@Nullable String>`, `String @Nullable []`
  * Nested types: `Outer.@Nullable Inner`
* **Runtime Enforcement:** Always pair `@NullMarked` signatures with `Objects.requireNonNull(param, NULL_<PARAM>_MSG)` on `public` constructors and `public` methods—never rely on JSpecify annotations to perform runtime null checks.

## 7. Immutability, Concurrency, Doclint & Spotless Formatting

* **Immutability First:** Prefer `record`s for transparent data carriers, `sealed` interfaces/classes for closed hierarchies, and unmodifiable collections (`List.of`, `Set.of`, `Map.copyOf`).
* **Concurrency & State:** Keep mutable state encapsulated behind explicit locks or atomic primitives; enforce single-owner or non-reentrant invariants clearly.
* **Modern Java Idioms:** Respect the detected Java release version; use pattern matching (`instanceof`, `switch`), `var` only when the right-hand type is obvious from the initializer, and `try-with-resources` for `AutoCloseable` resources.
* **Doclint Cleanliness:** When editing existing Javadocs or creating new `public` types/methods with Javadoc comments, ensure all `@param`, `@return`, and `@throws` tags match the method signature and compile cleanly under `-Xdoclint`.
* **Conditional Spotless Execution:** When `<uses_spotless>` is true, run `mvn spotless:apply` (Maven) or `./gradlew spotlessApply` (Gradle) after editing `.java` files so indentation, import ordering, and line wrapping conform to the repository's Spotless configuration.
