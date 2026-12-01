/**
 * Provides high-precision, thread-bound delay primitives and centralized per-thread management
 * infrastructure for blocking thread execution.
 *
 * <h2>Core Abstractions</h2>
 *
 * <ul>
 *   <li>{@link Delayer} &mdash; Thread-confined synchronous delay boundary supporting cancellation,
 *       interruption tracking, and reusable lifecycle resets.
 *   <li>{@link DelayerService} &mdash; Thread-safe registry that provisions and manages per-thread
 *       {@code Delayer} instances.
 * </ul>
 *
 * <h2>Available Implementations</h2>
 *
 * <ul>
 *   <li>{@link AdaptiveDelayer} / {@link AdaptiveDelayerService} &mdash; Hybrid park/spin-wait
 *       strategy that dynamically calibrates its spin window to absorb OS scheduler jitter.
 *   <li>{@link StandardParkDelayer} / {@link StandardParkDelayerService} &mdash; OS-level thread
 *       suspension via {@code LockSupport.parkNanos(long)}.
 *   <li>{@link SpinWaitDelayer} / {@link SpinWaitDelayerService} &mdash; Ultra-low-latency
 *       busy-wait strategy via {@code Thread.onSpinWait()}.
 * </ul>
 *
 * <p>All types in this package are {@link org.jspecify.annotations.NullMarked @NullMarked};
 * parameters and return values are non-null by default unless explicitly annotated with {@link
 * org.jspecify.annotations.Nullable @Nullable}.
 */
@NullMarked
package io.github.nullumie.jdelayer;

import org.jspecify.annotations.NullMarked;
