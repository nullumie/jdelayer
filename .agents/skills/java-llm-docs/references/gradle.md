# Gradle Build-Tool Rules

Use this reference when `"project.build_tool"` in `.agents/java-llm-docs.json` is `"gradle"` (or when `build.gradle` / `build.gradle.kts` is present).

## 1. Metadata & Published Module Discovery
* **Build File Coordinates:**
  * Read `group`, `version`, and `description` from root `build.gradle(.kts)` (or `gradle.properties`).
  * Read `rootProject.name` from `settings.gradle(.kts)` (or `publishing.publications` `artifactId` if overridden on a single-module root) as the root `artifact_id` and display `name`.
  * Read Java toolchain/release version from `java.toolchain.languageVersion`, `sourceCompatibility`, or `options.release`.
* **Published Modules:**
  * For single-module projects, treat the root project as the sole published artifact (unless `maven-publish` is explicitly disabled).
  * For multi-module builds, if `"project.modules"` is configured in `.agents/java-llm-docs.json`, read those subprojects; otherwise inspect `include(...)` statements in `settings.gradle(.kts)` and include only subprojects applying `java-library` or `java` with `maven-publish` configured (excluding `:benchmarks`, `:samples`, `:test-utils`, or subprojects without publishing tasks). Record each subproject's `name`, `description`, `group`, `artifactId` (defaulting to the subproject name unless overridden in `publishing.publications`), `version`, and license for `"project.modules"`.
  * Identify any `java-platform` BOM subproject if present.
* **Runtime Dependencies:** Inspect `dependencies { ... }` in each documented `build.gradle(.kts)` and record only `api`, `implementation`, and `runtimeOnly` configurations (exclude `testImplementation`, `testRuntimeOnly`, `testCompileOnly`, and `compileOnly`).

## 2. Unlisted Dependency Lookup (`-sources.jar` Fallback)
When acting as a reader for a third-party Gradle dependency where `"llm_docs.dependencies"` is omitted, unmatched, or points to a missing `entry_file`:
1. Resolve `<version>` from `build.gradle(.kts)`, `gradle/libs.versions.toml`, or `./gradlew dependencies --configuration compileClasspath`.
2. Locate `<artifactId>-<version>-sources.jar` in `~/.gradle/caches/modules-2/files-2.1/<groupId>/<artifactId>/<version>/`.
3. Read the target `.java` file directly from the archive without extracting into the workspace (e.g., `unzip -p <sources-jar> <package/path/ClassName.java>`).
4. Fall back to `javap -cp <binary-jar> <fqcn>` only if `-sources.jar` is not present locally.
