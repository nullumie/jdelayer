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
 * Provides thread-safe, centralized management of delays using one delayer per calling thread.
 *
 * @see Delayer
 */
public interface DelayerService extends AutoCloseable {

    /**
     * Returns whether this service has been closed.
     *
     * @return {@code true} if closed; {@code false} otherwise
     */
    boolean isClosed();

    /**
     * Returns whether the registered delayer for the specified thread is currently executing a
     * delay.
     *
     * @param thread the target thread
     * @return {@code true} if its registered delayer is delaying; {@code false} if no delayer is
     *     registered or it is not delaying
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean isDelaying(Thread thread);

    /**
     * Returns whether the registered delayer for the specified thread is in its canceled state.
     *
     * @param thread the target thread
     * @return {@code true} if its registered delayer is canceled; {@code false} if no delayer is
     *     registered or it is not canceled
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean isCanceled(Thread thread);

    /**
     * Returns whether the registered delayer for the specified thread reports an interrupted state.
     *
     * @param thread the target thread
     * @return {@code true} if its registered delayer reports interruption; {@code false} if no
     *     delayer is registered or it does not report interruption
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean isInterrupted(Thread thread);

    /**
     * Returns whether a delayer is registered for the specified thread.
     *
     * @param thread the target thread
     * @return {@code true} if a delayer context exists; {@code false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean hasDelayer(Thread thread);

    /**
     * Releases the specified thread, removing its delayer context and attempting to cancel its
     * delayer. If the delayer is being provisioned, the request prevents it from being registered
     * and cancels it when available. If cancellation succeeds while a delay is in flight, that
     * delay will fail with {@link CanceledDelayException}; a delayer already in the interrupted
     * state remains interrupted.
     *
     * @param thread the target thread
     * @return {@code true} if a registered context was released or a release request was retained
     *     during provisioning; {@code false} otherwise
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean release(Thread thread);

    /**
     * Releases all threads, attempting to cancel their delayers and clearing all internal contexts.
     * Pending delayers are canceled without being registered. In-flight delays whose delayers
     * transition to the canceled state will fail with {@link CanceledDelayException}; delayers
     * already in the interrupted state remain interrupted.
     *
     * @return {@code true} if at least one registered context was released or a release request was
     *     retained during provisioning; {@code false} otherwise
     * @throws IllegalStateException if this service is closed
     */
    boolean releaseAll();

    /**
     * Releases the calling thread's delayer from this service.
     *
     * <p><b>Default implementation:</b> Delegates to {@link #release(Thread)} with the calling
     * thread.
     *
     * @return {@code true} if a registered context was released or a release request was retained
     *     during provisioning; {@code false} otherwise
     * @throws IllegalStateException if this service is closed
     * @see #release(Thread)
     */
    default boolean release() {
        return release(Thread.currentThread());
    }

    /**
     * Delays the calling thread for the specified duration starting from the current time.
     *
     * <p>A non-positive duration does not wait, but the implementation still validates the service
     * state and time unit.
     *
     * <p><b>Default implementation:</b> Delegates to {@link #delay(long, long, TimeUnit)} using the
     * current {@link System#nanoTime()} as the start timestamp.
     *
     * @param duration the delay duration; non-positive values do not wait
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
     * Delays the calling thread for the specified duration relative to a start timestamp.
     *
     * <p>A non-positive duration or a start timestamp whose duration has already elapsed does not
     * wait, but the implementation still validates the service state and time unit.
     *
     * @param startNanoTime the start timestamp in nanoseconds relative to {@link System#nanoTime()}
     * @param duration the delay duration from {@code startNanoTime}; non-positive values do not
     *     wait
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
     * Delays the calling thread until the specified deadline.
     *
     * <p>A deadline that has passed does not wait, but the implementation still validates the
     * service state.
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
     * without interrupting its thread if cancellation succeeds. If the delayer is being
     * provisioned, the cancellation request is retained and applied when it is registered.
     * Subsequent delays on a canceled delayer fail until {@link #reset()} is called.
     *
     * @param thread the target thread
     * @return {@code true} if cancellation was initiated for the delayer or first retained during
     *     provisioning; {@code false} if no delayer is registered or being provisioned, a request
     *     was already retained during provisioning, or the delayer is already canceled or
     *     interrupted
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    boolean cancel(Thread thread);

    /**
     * Attempts to cancel all delayers managed by this service, waking active delays without
     * interrupting their threads when cancellation succeeds. Cancellation requests for delayers
     * being provisioned are retained and applied when they are registered. Subsequent delays on
     * canceled delayers fail until {@link #reset()} is called on each thread.
     *
     * @return {@code true} if at least one delayer transitioned to canceled or a cancellation
     *     request was retained during provisioning; {@code false} otherwise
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
     * Closes this service, releasing all thread contexts and attempting to cancel their delayers.
     * Delayers being provisioned are canceled when available and are not registered. In-flight
     * delays whose delayers transition to the canceled state will fail with {@link
     * CanceledDelayException}; delayers already in the interrupted state remain interrupted.
     * Subsequent operations other than {@link #isClosed()} and {@code close()} throw {@link
     * IllegalStateException}. Repeated calls have no effect.
     */
    @Override
    void close();
}
