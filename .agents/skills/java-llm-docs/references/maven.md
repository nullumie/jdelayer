# Maven Build-Tool Rules

Use this reference when `pom.xml` is present at the repository root.

## 1. Metadata & Published Module Discovery
* **Build File Coordinates:** Read `<groupId>` (inheriting from `<parent>` if omitted), `<artifactId>`, `<version>`, `<name>`, `<description>`, `<maven.compiler.release>` (or `maven-compiler-plugin` `<release>`/`<source>`), and `<licenses>` from root `pom.xml` (and each published child `pom.xml`).
* **Published Modules:**
  * For single-module projects, treat root `pom.xml` as the sole published artifact (unless `<maven.deploy.skip>true</maven.deploy.skip>` is set).
  * For multi-module reactors, inspect `<modules>` in root `pom.xml` and include all published modules, excluding internal test harnesses, benchmarks, samples, or any module setting `<maven.deploy.skip>true</maven.deploy.skip>`.
  * Identify any `<packaging>pom</packaging>` BOM module if present.
* **JPMS Module Discovery:** For each published JAR module, check `src/main/java/module-info.java` (or `<module>/src/main/java/module-info.java`) for `module <name>`, or `maven-jar-plugin` `<archive><manifestEntries><Automatic-Module-Name>` in `pom.xml`.
* **Runtime Dependencies:** Inspect `<dependencies>` in each documented `pom.xml` and record only dependencies with default (`compile`) or `runtime` scope (exclude `test`, `provided`, and `optional` unless required at runtime).

## 2. Unlisted Dependency Lookup (`-sources.jar` Fallback)
When acting as a reader for a third-party Maven dependency where `"java-llm-docs.dependencies"` in `.agents/settings.json` is omitted, unmatched, or points to a missing `entry_file`:
1. Resolve `<version>` from `pom.xml` (or run `mvn dependency:list` if managed by a parent POM or BOM).
2. Locate `<artifactId>-<version>-sources.jar` in `~/.m2/repository/<groupId-path>/<artifactId>/<version>/`.
3. Read the target `.java` file directly from the archive without extracting into the workspace (e.g., `unzip -p <sources-jar> <package/path/ClassName.java>`).
4. Fall back to `javap -cp <binary-jar> <fqcn>` only if `-sources.jar` is not present locally.
