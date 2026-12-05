# JDelayer

A high-precision Java concurrency library for low-latency, cancelable thread delays using relative durations or
`System.nanoTime()` deadlines. Provides both strict thread-bound delayers (`Delayer`) and centralized multi-thread
lifecycle management (`DelayerService`).

## Requirements

- **Java:** 21 or higher

## Features

- **Relative & Absolute Delays:** Block execution using relative time durations or precise absolute deadlines aligned
  with `System.nanoTime()`.
- **Thread-Bound Safety:** Enforce deterministic boundaries where only explicit, designated threads are authorized to
  execute a delay sequence via `Delayer`, backed by runtime thread-confinement checks (`WrongThreadException`).
- **Centralized Orchestration:** Provision, track, and manage per-thread delayers across concurrent execution paths
  through a unified `DelayerService`.
- **Premature Aborts & Unblocking:** Forcefully unblock waiting threads via `cancel()`, `cancel(Thread)`, `cancelAll()`,
  `release()`, `release(Thread)`, `releaseAll()`, or `close()`. Target threads unblock immediately with a
  `CanceledDelayException`.
- **Sticky States & Explicit Reuse:** Calling `cancel()` or externally interrupting a thread transitions its `Delayer`
  into a sticky `CANCELED` or `INTERRUPTED` state—preserving the thread's interrupt status on external interruption—and
  preventing subsequent delays until `reset()` is explicitly invoked on that thread.
- **Resource Lifecycle & Terminated Thread Cleanup:** Reclaim registry entries explicitly via `release()` or
  `release(Thread)` when a thread finishes. Dead-thread entries are also expunged during a subsequent delayer
  provisioning operation; they may remain registered until then.
  `DelayerService` implements `AutoCloseable` with idempotent `close()` semantics, rejecting post-close operations with
  `IllegalStateException`.

## Performance Profiles & Implementations

JDelayer provides three distinct implementation pairs of `Delayer` and `DelayerService` tailored for different latency
profiles and CPU overhead budgets:

- **`AdaptiveDelayer` / `AdaptiveDelayerService`:** Dynamically transitions between thread parking
  (`LockSupport.parkNanos`)
  and aggressive spinning (`Thread.onSpinWait()`) based on an exponentially smoothed calibration of OS scheduler jitter.
  Provides configurable tuning parameters for a balanced, general-purpose profile across mixed workloads.
- **`SpinWaitDelayer` / `SpinWaitDelayerService`:** Designed for low-latency, jitter-sensitive hot paths. Uses
  busy-waiting (`Thread.onSpinWait()`) to avoid parking overhead, at the expense of continuous CPU core utilization;
  actual timing accuracy still depends on OS scheduling and thread preemption.
- **`StandardParkDelayer` / `StandardParkDelayerService`:** Relies on standard OS thread scheduling primitives
  (`LockSupport.parkNanos`). It is highly CPU-efficient and ideal for microsecond-to-millisecond constraints where
  yielding CPU cycles is mandatory.

## Exception Handling

Both delay termination exceptions derive from `InterruptedException`, allowing callers to catch them
individually for fine-grained lifecycle handling or catch `InterruptedException` directly to handle any premature delay
termination in a single block:

- **`CanceledDelayException`** *(extends `InterruptedException`)*: Thrown inside `delay()` when an active delay is
  prematurely aborted via `cancel()`, `cancel(Thread)`, `cancelAll()`, `release()`, `release(Thread)`, `releaseAll()`,
  or `close()`, or when `delay()` is invoked on a `Delayer` already in a canceled state prior to `reset()`.
- **`InterruptedDelayException`** *(extends `InterruptedException`)*: Thrown inside `delay()` when the bound thread is
  interrupted via standard JVM thread mechanisms (`Thread.interrupt()`) prior to or during execution, or when `delay()`
  is invoked on a `Delayer` already in an interrupted state prior to `reset()`. Unlike standard JDK blocking methods,
  this exception preserves the thread's interrupt status until `reset()` is called.
- **`WrongThreadException`** *(extends `RuntimeException`)*: Thrown when thread-confined operations (`delay` or `reset`)
  are invoked on a `Delayer` from an unauthorized thread.

*Note: Calling operations on a closed `DelayerService` after `close()` has been invoked will throw an
`IllegalStateException`.*

## Installation

### Maven

```xml
<dependency>
    <groupId>io.github.nullumie</groupId>
    <artifactId>jdelayer</artifactId>
    <version>2.0.0</version>
</dependency>
```

### Gradle (Groovy)

```groovy
implementation 'io.github.nullumie:jdelayer:2.0.0'
```

### Gradle (Kotlin)

```kotlin
implementation("io.github.nullumie:jdelayer:2.0.0")
```

## Quick Start

JDelayer can be integrated in two ways depending on your application structure:

1. **`Delayer`**: Localized, thread-bound boundary for standalone single-thread precision delays.
2. **`DelayerService`**: Centralized service for orchestrating delays across multiple concurrent worker threads.

### 1. Standalone Thread Boundary (`Delayer`)

Use `Delayer` directly when thread execution is localized and does not require multi-thread service orchestration.

#### Single-Shot Execution (Terminating Thread)

When the bound thread will exit after completing or aborting its work, `reset()` is unnecessary:

```java
import io.github.nullumie.jdelayer.Delayer;
import io.github.nullumie.jdelayer.AdaptiveDelayer;
import io.github.nullumie.jdelayer.CanceledDelayException;
import io.github.nullumie.jdelayer.InterruptedDelayException;

import java.util.concurrent.TimeUnit;

public class SingleShotDelayerExample {
    public static void main(String[] args) {
        // Instantiate a thread-bound delayer instance bound to the current thread
        Delayer delayer = new AdaptiveDelayer(
                Thread.currentThread(), 2_000_000, 15_625_000, 0.5, 0.0025d, 0.10d
        );

        try {
            System.out.println("Executing high-precision relative delay...");
            delayer.delay(500, TimeUnit.MILLISECONDS);

            System.out.println("Executing deadline delay using System.nanoTime()...");
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(500);
            delayer.delay(deadline);

            System.out.println("Delay sequence complete!");
        } catch (CanceledDelayException e) {
            System.out.println("Delay was canceled.");
            // Only call delayer.reset() if the bound thread is still alive and will reuse this instance.
            // Since main() is exiting and this thread will terminate, reset() is omitted here.
        } catch (InterruptedDelayException e) {
            System.out.println("Delay was interrupted.");
            // The thread's interrupt status remains set automatically; only call delayer.reset()
            // if the bound thread remains alive and will reuse this delayer.
        }
    }
}
```

#### Persistent Worker Loop (`reset()` & Reuse)

When a long-lived worker thread stays alive and reuses the same `Delayer` across iterations, call
`delayer.reset()` to clear `CANCELED` or `INTERRUPTED` states before the next cycle:

```java
import io.github.nullumie.jdelayer.Delayer;
import io.github.nullumie.jdelayer.AdaptiveDelayer;
import io.github.nullumie.jdelayer.CanceledDelayException;
import io.github.nullumie.jdelayer.InterruptedDelayException;

import java.util.concurrent.TimeUnit;

public class PersistentLoopDelayerExample {
    public static void main(String[] args) {
        Delayer delayer = new AdaptiveDelayer(
                Thread.currentThread(), 2_000_000, 15_625_000, 0.5, 0.0025d, 0.10d
        );

        boolean running = true;
        while (running) {
            try {
                // Perform periodic work
                System.out.println("Tick at: " + System.nanoTime());

                // Delay until the next cycle
                delayer.delay(100, TimeUnit.MILLISECONDS);
            } catch (CanceledDelayException e) {
                System.out.println("Current tick canceled; resetting delayer for next iteration.");
                // The thread stays alive and reuses the delayer, so reset() is required
                delayer.reset();
            } catch (InterruptedDelayException e) {
                System.out.println("Worker interrupted; shutting down loop.");
                // Thread is exiting the loop (and interrupt status stays preserved), so reset() is not needed
                running = false;
            }
        }
    }
}
```

### 2. Multi-Thread Service Orchestration (`DelayerService`)

Use `DelayerService` when multiple worker threads require managed, thread-bound delayers with centralized lifecycle
control (`cancelAll()`, `release()`, and `AutoCloseable` shutdown). `AdaptiveDelayerService` automatically provisions an
`AdaptiveDelayer` per calling thread on demand.

#### Single-Shot Execution (`release()` on Thread Termination)

When a short-lived worker thread finishes its work and will terminate, call
`release(Thread.currentThread())` to immediately remove and cancel its entry from the service registry rather than
waiting for lazy cleanup:

```java
import io.github.nullumie.jdelayer.AdaptiveDelayerService;
import io.github.nullumie.jdelayer.CanceledDelayException;
import io.github.nullumie.jdelayer.DelayerService;
import io.github.nullumie.jdelayer.InterruptedDelayException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SingleShotDelayerServiceExample {
    public static void main(String[] args) throws InterruptedException {
        try (DelayerService delayerService = new AdaptiveDelayerService(
                2_000_000, 15_625_000, 0.5, 0.0025d, 0.10d
        );
             ExecutorService executor = Executors.newCachedThreadPool()) {

            executor.submit(() -> {
                try {
                    System.out.println("Executing high-precision relative delay...");
                    delayerService.delay(500, TimeUnit.MILLISECONDS);

                    System.out.println("Executing deadline delay using System.nanoTime()...");
                    long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(500);
                    delayerService.delay(deadline);

                    System.out.println("Delay sequence complete!");
                } catch (CanceledDelayException e) {
                    System.out.println("Delay was canceled.");
                } catch (InterruptedDelayException e) {
                    System.out.println("Delay was interrupted.");
                } finally {
                    // Since this task is ending and the thread will not reuse the delayer,
                    // release it from the service instead of calling reset()
                    if (!delayerService.isClosed()) {
                        delayerService.release();
                    }
                }
            });

            executor.shutdown();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
```

#### Persistent Worker Loop (`reset()` & Reuse)

When long-lived worker threads stay alive and reuse their assigned delayer across iterations, call
`delayerService.reset()` to clear `CANCELED` or `INTERRUPTED` states before the next cycle:

```java
import io.github.nullumie.jdelayer.AdaptiveDelayerService;
import io.github.nullumie.jdelayer.CanceledDelayException;
import io.github.nullumie.jdelayer.DelayerService;
import io.github.nullumie.jdelayer.InterruptedDelayException;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

public class PersistentLoopDelayerServiceExample {
    private static void awaitDelaying(DelayerService delayerService, Thread thread)
            throws InterruptedException {
        long start = System.nanoTime();
        long timeout = TimeUnit.SECONDS.toNanos(5);
        while (!delayerService.isDelaying(thread)) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Interrupted while waiting for worker delay");
            }
            if (System.nanoTime() - start >= timeout) {
                throw new IllegalStateException("Worker did not enter a delay in time");
            }
            Thread.onSpinWait();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        try (DelayerService delayerService = new AdaptiveDelayerService(
                2_000_000, 15_625_000, 0.5, 0.0025d, 0.10d
        );
             ExecutorService executor = Executors.newFixedThreadPool(2)) {

            CountDownLatch workersReady = new CountDownLatch(2);
            CountDownLatch cancellationsHandled = new CountDownLatch(2);
            CountDownLatch secondDelaysCompleted = new CountDownLatch(2);
            AtomicInteger workerIndex = new AtomicInteger();
            AtomicReferenceArray<Thread> workerThreads = new AtomicReferenceArray<>(2);

            Runnable workerTask = () -> {
                workerThreads.set(workerIndex.getAndIncrement(), Thread.currentThread());
                workersReady.countDown();
                String name = Thread.currentThread().getName();
                boolean running = true;
                boolean canceledOnce = false;
                while (running) {
                    try {
                        System.out.println("[" + name + "] Tick at: " + System.nanoTime());
                        delayerService.delay(
                                canceledOnce ? 100 : 1,
                                canceledOnce ? TimeUnit.MILLISECONDS : TimeUnit.DAYS);
                        if (canceledOnce) {
                            secondDelaysCompleted.countDown();
                            running = false;
                        }
                    } catch (CanceledDelayException e) {
                        System.out.println("[" + name + "] Current tick canceled; resetting for next iteration.");
                        if (!delayerService.isClosed()) {
                            delayerService.reset();
                            canceledOnce = true;
                            cancellationsHandled.countDown();
                        } else {
                            running = false;
                        }
                    } catch (InterruptedDelayException e) {
                        System.out.println("[" + name + "] Worker interrupted; releasing and shutting down.");
                        running = false;
                    }
                }
                if (!delayerService.isClosed()) {
                    delayerService.release();
                }
            };

            executor.submit(workerTask);
            executor.submit(workerTask);

            try {
                if (!workersReady.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Workers did not start in time");
                }
                awaitDelaying(delayerService, workerThreads.get(0));
                awaitDelaying(delayerService, workerThreads.get(1));

                // Cancel both active delays; each worker resets and completes one more delay.
                delayerService.cancelAll();
                if (!cancellationsHandled.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Workers did not handle cancellation in time");
                }
                if (!secondDelaysCompleted.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Workers did not complete their next delay in time");
                }

                // Both workers have reused their delayers successfully; shut down normally.
                executor.shutdown();
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Workers did not shut down in time");
                }
            } finally {
                if (!executor.isTerminated()) {
                    delayerService.cancelAll();
                    executor.shutdownNow();
                }
            }
        }
    }
}
```

## License

This project is licensed under the GNU Lesser General Public License v3.0 only (LGPL-3.0-only). For full terms,
permissions, and compliance details, please refer to the main [LICENSE.md](LICENSE.md) file at the root of this
repository.