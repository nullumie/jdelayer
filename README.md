# JDelayer

JDelayer is a lightweight, high-precision Java library for cancelable thread delays.

- Delay a bound thread for a duration or until a `System.nanoTime()`-based deadline.
- Cancel an active delay without interrupting the target thread.
- Use per-thread services to manage delayers, with standard parking, spin-wait, or adaptive strategies.

## Installation

Requires Java 21 or newer.

Maven (`pom.xml`):

```xml
<dependencies>
    <dependency>
        <groupId>io.github.nullumie</groupId>
        <artifactId>jdelayer</artifactId>
        <version>2.0.0</version>
    </dependency>
</dependencies>
```

Gradle (Kotlin DSL, `build.gradle.kts`):

```kotlin
dependencies {
    implementation("io.github.nullumie:jdelayer:2.0.0")
}
```

Gradle (Groovy DSL, `build.gradle`):

```groovy
dependencies {
    implementation 'io.github.nullumie:jdelayer:2.0.0'
}
```

## Quick Start

Create the delayer on the thread that will call it. Delay operations are synchronous and thread-bound.

```java
import io.github.nullumie.jdelayer.StandardParkDelayer;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        var delayer = new StandardParkDelayer(Thread.currentThread());
        delayer.delay(100, TimeUnit.MILLISECONDS);
    }
}
```

For example, use a `DelayerService` to pace work between items. It provisions a delayer for the calling thread on the first delay:

```java
import io.github.nullumie.jdelayer.StandardParkDelayerService;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class BatchProcessor {
    public static void main(String[] args) throws InterruptedException {
        var items = List.of("first", "second", "third");
        try (var service = new StandardParkDelayerService()) {
            for (int i = 0; i < items.size(); i++) {
                System.out.println("Processing " + items.get(i));
                if (i + 1 < items.size()) {
                    service.delay(100, TimeUnit.MILLISECONDS);
                }
            }
        }
    }
}
```

If a canceled delayer will be reused, call `reset()` on its bound thread before the next delay (most commonly after catching `CanceledDelayException`). Call `release()` when a thread no longer needs its context in a longer-lived service; closing the service releases all remaining contexts.

## AI & LLM Documentation

Use the integration overview for a quick introduction, or the API package index to find focused, self-contained references for the public Java APIs.

### Workspace Setup

Clone this repository alongside the project that will use JDelayer. Keep both repositories as siblings in a shared `workspace/` directory; the library folder name is `jdelayer`, matching `<artifactId>` in `pom.xml`:

```text
workspace/
├── your-project/
└── jdelayer/
```

From `your-project/`, reference either `../jdelayer/llms.txt` for integration guidance or `../jdelayer/docs/llm/index.txt` for the package index in your agent configuration (`AGENTS.md`, `CLAUDE.md`, or `.cursorrules`).

### Entry Points

- [`llms.txt`](./llms.txt): integration overview with dependency details and guidance on choosing an API.
- [API Package Index](./docs/llm/index.txt): explains the package layout and links to self-contained references in [`docs/llm/package/`](./docs/llm/package/).

## License

JDelayer is distributed under the GNU Lesser General Public License v3.0 only (SPDX identifier: `LGPL-3.0-only`).

- [Project license information](./LICENSE.md)
- [Full license text](./licenses/lgpl3.txt)