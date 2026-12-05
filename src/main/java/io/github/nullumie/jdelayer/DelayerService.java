/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (c) 2026 Nullumie
 *
 * This library is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this library. If not, see <https://www.gnu.org/licenses/>
 * and <https://gnu.org>.
 */
package io.github.nullumie.jdelayer;

import java.util.concurrent.TimeUnit;

/**
 * Provides centralized management for per-thread delay operations.
 *
 * @see Delayer
 */
public interface DelayerService extends AutoCloseable {

    /**
     * Checks whether this service has been closed.
     *
     * @return {@code true} if closed; {@code false} otherwise
     */
    boolean isClosed();

    /**
     * Checks if the specified thread is currently executing a delay operation.
     *
     * @param thread the target thread
     * @return {@code true} if delaying; {@code false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean isDelaying(Thread thread);

    /**
     * Checks if the delayer associated with the specified thread is in a canceled state.
     *
     * @param thread the target thread
     * @return {@code true} if canceled; {@code false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean isCanceled(Thread thread);

    /**
     * Checks if the delayer associated with the specified thread is in an interrupted state.
     *
     * @param thread the target thread
     * @return {@code true} if interrupted; {@code false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean isInterrupted(Thread thread);

    /**
     * Checks whether a delayer context is registered for the specified thread.
     *
     * @param thread the target thread
     * @return {@code true} if a delayer context exists; {@code false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean hasDelayer(Thread thread);

    /**
     * Releases the specified thread, removing its delayer context and attempting to cancel its
     * delayer. If cancellation succeeds while a delay is in flight, that delay will fail with
     * {@link CanceledDelayException}; a delayer already in the interrupted state remains
     * interrupted.
     *
     * @param thread the target thread
     * @return {@code true} if a delayer context was registered for the thread and released; {@code
     *     false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean release(Thread thread);

    /**
     * Releases all threads, attempting to cancel their delayers and clearing all internal contexts.
     * In-flight delays whose delayers transition to the canceled state will fail with {@link
     * CanceledDelayException}; delayers already in the interrupted state remain interrupted.
     *
     * @return {@code true} if at least one delayer context was registered and released; {@code
     *     false} otherwise
     * @throws IllegalStateException if this service is closed
     */
    boolean releaseAll();

    /**
     * Releases the calling thread from this service.
     *
     * @return {@code true} if a delayer context was registered for the calling thread and released;
     *     {@code false} otherwise
     * @throws IllegalStateException if this service is closed
     * @see #release(Thread)
     */
    default boolean release() {
        return release(Thread.currentThread());
    }

    /**
     * Blocks the current thread for the specified duration starting from the current time.
     *
     * @param duration the length of time to delay
     * @param unit the time unit of {@code duration}
     * @throws InterruptedDelayException if interrupted during the delay or if already in an
     *     interrupted state
     * @throws CanceledDelayException if canceled during the delay (including via {@link #close()}
     *     or {@link #release(Thread)}) or if already in a canceled state
     * @throws NullPointerException if {@code unit} is {@code null}
     * @throws IllegalStateException if this service is already closed when invoked
     */
    default void delay(long duration, TimeUnit unit)
            throws InterruptedDelayException, CanceledDelayException {
        delay(System.nanoTime(), duration, unit);
    }

    /**
     * Blocks the current thread for the specified duration relative to a given start timestamp.
     *
     * @param startNanoTime the start timestamp in nanoseconds relative to {@link System#nanoTime()}
     * @param duration the duration to delay from {@code startNanoTime}
     * @param unit the time unit of {@code duration}
     * @throws InterruptedDelayException if interrupted during the delay or if already in an
     *     interrupted state
     * @throws CanceledDelayException if canceled during the delay (including via {@link #close()}
     *     or {@link #release(Thread)}) or if already in a canceled state
     * @throws NullPointerException if {@code unit} is {@code null}
     * @throws IllegalStateException if this service is already closed when invoked
     */
    void delay(long startNanoTime, long duration, TimeUnit unit)
            throws InterruptedDelayException, CanceledDelayException;

    /**
     * Blocks the current thread until the specified deadline.
     *
     * @param deadline absolute timestamp in nanoseconds relative to {@link System#nanoTime()}
     * @throws InterruptedDelayException if interrupted during the wait or if already in an
     *     interrupted state
     * @throws CanceledDelayException if canceled during the wait (including via {@link #close()} or
     *     {@link #release(Thread)}) or if already in a canceled state
     * @throws IllegalStateException if this service is already closed when invoked
     */
    void delay(long deadline) throws InterruptedDelayException, CanceledDelayException;

    /**
     * Attempts to cancel the delayer associated with the specified thread, waking any active delay
     * without interrupting its thread if cancellation succeeds. Subsequent delays on a canceled
     * delayer fail until {@link #reset()} is called.
     *
     * @param thread the target thread
     * @return {@code true} if the delayer for {@code thread} transitioned to canceled; {@code
     *     false} if no delayer is registered, or it is already canceled or interrupted
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean cancel(Thread thread);

    /**
     * Attempts to cancel all delayers managed by this service, waking active delays without
     * interrupting their threads when cancellation succeeds. Subsequent delays on canceled delayers
     * fail until {@link #reset()} is called on each thread.
     *
     * @return {@code true} if at least one delayer transitioned to canceled; {@code false}
     *     otherwise
     * @throws IllegalStateException if this service is closed
     */
    boolean cancelAll();

    /**
     * Resets the delayer associated with the current thread from a canceled or interrupted state
     * back to idle so it can be reused for subsequent delays. If reset from the interrupted state,
     * this also clears the current thread's interrupt flag; resetting from the canceled state
     * leaves the flag unchanged.
     *
     * @return {@code true} if a delayer for the current thread was reset; {@code false} otherwise
     * @throws IllegalStateException if this service is closed
     */
    boolean reset();

    /**
     * Closes the service, releasing all thread contexts and attempting to cancel their delayers.
     * In-flight delays whose delayers transition to the canceled state will fail with {@link
     * CanceledDelayException}; delayers already in the interrupted state remain interrupted.
     * Subsequent operations other than {@link #isClosed()} and {@code close()} throw {@link
     * IllegalStateException}.
     */
    @Override
    void close();
}
