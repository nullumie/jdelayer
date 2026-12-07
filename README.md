# JDelayer

JDelayer is a lightweight, high-precision Java library for cancelable thread delays.

- Delay a bound thread for a duration or until a `System.nanoTime()`-based deadline.
- Cancel an active delay without interrupting the target thread.
- Use per-thread services to manage delayers, with standard parking, spin-wait, or adaptive strategies.

## Installation

Requires Java 21 or newer. JDelayer has no runtime dependencies; JSpecify is a `provided` dependency for nullness annotations.

Maven:

```xml
<dependency>
    <groupId>io.github.nullumie</groupId>
    <artifactId>jdelayer</artifactId>
    <version>2.0.0</version>
</dependency>
```

Gradle (Kotlin DSL):

```kotlin
implementation("io.github.nullumie:jdelayer:2.0.0")
```

Gradle (Groovy DSL):

```groovy
implementation 'io.github.nullumie:jdelayer:2.0.0'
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

For per-thread delayers provisioned on demand, use a `DelayerService`:

```java
import io.github.nullumie.jdelayer.StandardParkDelayerService;
import java.util.concurrent.TimeUnit;

public class ServiceExample {
    public static void main(String[] args) throws InterruptedException {
        try (var service = new StandardParkDelayerService()) {
            service.delay(100, TimeUnit.MILLISECONDS);
        }
    }
}
```

## AI & LLM Documentation

### Workspace Setup

Clone this repository alongside your project and reference its LLM documentation from your agent configuration:

```text
workspace/
├── your-project/
│   └── AGENTS.md, CLAUDE.md, or .cursorrules
└── jdelayer/
    ├── llms.txt
    └── docs/
        └── llm/
            └── index.txt
```

In your project's `AGENTS.md`, `CLAUDE.md`, or `.cursorrules`, point agents to `../jdelayer/llms.txt` or `../jdelayer/docs/llm/index.txt`.

### Entry Points

- [LLM integration guide](./llms.txt): Dependency details and guidance for choosing an API.
- [LLM API Package Index](./docs/llm/index.txt): Package overview linking to the self-contained API references in [`docs/llm/package/`](./docs/llm/package/).

## License

JDelayer is licensed under the [GNU Lesser General Public License v3.0 only](licenses/lgpl3.txt) (`LGPL-3.0-only`). See [LICENSE.md](LICENSE.md) for a summary.