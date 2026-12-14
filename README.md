# JDelayer

JDelayer is a lightweight Java library for delaying thread execution with park, spin-wait, or adaptive park-and-spin strategies. Use a thread-bound `Delayer` directly, or manage independent per-thread delay state through a `DelayerService`.

## Features

- Delay for a duration or until an absolute deadline based on `System.nanoTime()`.
- Select parking for lower CPU use, spinning for very short waits, or adaptive park-and-spin behavior.
- Cancel an active delay or a delayer being provisioned without interrupting the target thread.
- Reuse delayers after cancellation or interruption by resetting their state.
- Provision and manage per-thread delayers through a service.

Delay precision depends on operating-system scheduling; delays are not hard real-time guarantees.

## Requirements

- Java 21 or later.

## Installation

### Maven

```xml
<dependency>
  <groupId>io.github.nullumie</groupId>
  <artifactId>jdelayer</artifactId>
  <version>2.0.0</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.nullumie:jdelayer:2.0.0")
```

### Gradle (Groovy DSL)

```groovy
implementation 'io.github.nullumie:jdelayer:2.0.0'
```

### Java Platform Module System (JPMS)

Named modules can depend on JFrameRate with this declaration:

```java
module com.example.application {
    requires io.github.nullumie.jdelayer;
}
```

## Quick Start

`DelayerService` creates a delayer for each thread on its first delay request. Close the service when it is no longer needed.

```java
import io.github.nullumie.jdelayer.CanceledDelayException;
import io.github.nullumie.jdelayer.DelayerService;
import io.github.nullumie.jdelayer.InterruptedDelayException;
import io.github.nullumie.jdelayer.StandardParkDelayerService;
import java.util.concurrent.TimeUnit;

public class DelayExample {
    public static void main(String[] args)
            throws InterruptedDelayException, CanceledDelayException {
        try (DelayerService service = new StandardParkDelayerService()) {
            service.delay(10, TimeUnit.MILLISECONDS);
        }
    }
}
```

## Usage & Key Concepts

### Choose a strategy

Each strategy is available as a `Delayer` and a `DelayerService`:

| Strategy | Delayer | Service | Behavior |
| :--- | :--- | :--- | :--- |
| Standard park | `StandardParkDelayer` | `StandardParkDelayerService` | Parks with `LockSupport.parkNanos`; generally the most CPU-efficient option. |
| Spin wait | `SpinWaitDelayer` | `SpinWaitDelayerService` | Busy-waits with `Thread.onSpinWait`; consumes a CPU core and is intended for very short waits. |
| Adaptive | `AdaptiveDelayer` | `AdaptiveDelayerService` | Parks for most of the delay, then spins near the deadline while adapting to observed wake-up jitter. |

Use a `Delayer` when one thread should own and control an instance. Use a `DelayerService` when threads need separate delay state managed by a shared service.

### Cancellation, interruption, and lifecycle

With the built-in implementations, call `Delayer.cancel()` or `DelayerService.cancel(Thread)` from another thread to attempt cancellation without setting the target thread's interrupt flag. A service also retains cancellation requests made while a target delayer is being provisioned and applies them when it is registered; `cancelAll()` covers those requests too. Cancellation and interruption are sticky states: subsequent delays fail with `CanceledDelayException` or `InterruptedDelayException` until reset. With a `Delayer`, call `reset()` on its bound thread; with a service, `reset()` resets the calling thread's delayer. Resetting an interrupted delayer clears that thread's interrupt flag.

A service's `release()` removes the calling thread's context; `release(Thread)` can remove a specific thread's context. If release occurs while a delayer is being provisioned, the service retains the request, cancels the delayer when available, and does not register it. `releaseAll()` and closing the service also cover delayers being provisioned. A closed service cannot be reused.

## Documentation

* **LLM / AI Agent Docs:** [`llms.txt`](llms.txt) and [`docs/llm/index.txt`](docs/llm/index.txt) — provide these files (via raw GitHub URLs or a local clone in your workspace) to your AI coding assistant (Claude Code, Cursor, Copilot, Codex) for token-efficient API usage.

## License

Licensed under the [GNU Lesser General Public License v3.0 only](LICENSE.md).