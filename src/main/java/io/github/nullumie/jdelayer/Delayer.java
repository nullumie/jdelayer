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

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Defines a thread-bound controller for synchronous delays.
 *
 * <p>Implementations bind delay and reset operations to one thread. State queries and cancellation
 * may be called from other threads.
 */
public interface Delayer {

    /**
     * Returns whether a delay is currently in progress.
     *
     * @return {@code true} if delaying; {@code false} otherwise
     */
    boolean isDelaying();

    /**
     * Returns whether this delayer is in its sticky canceled state.
     *
     * @return {@code true} if canceled; {@code false} otherwise
     */
    boolean isCanceled();

    /**
     * Returns whether this delayer is interrupted or its bound thread is interrupted while the
     * delayer is not canceled.
     *
     * @return {@code true} if this delayer is in its sticky interrupted state, or its bound thread
     *     is interrupted while the delayer is not canceled; {@code false} otherwise. A sticky
     *     interrupted state remains {@code true} until {@link #reset()} is called.
     */
    boolean isInterrupted();

    /**
     * Delays the bound thread for the specified duration starting from the current time.
     *
     * <p>A non-positive duration does not wait, but the implementation still validates the call's
     * thread and lifecycle state.
     *
     * <p><b>Default implementation:</b> Validates {@code unit} and delegates to {@link #delay(long,
     * long, TimeUnit)} using the current {@link System#nanoTime()} as the start timestamp.
     *
     * @param duration the delay duration; non-positive values do not wait
     * @param unit the time unit of {@code duration}
     * @throws InterruptedDelayException if interrupted during the delay or if already in an
     *     interrupted state
     * @throws CanceledDelayException if canceled during the delay or if already in a canceled state
     * @throws WrongThreadException if called from an unauthorized thread
     * @throws IllegalStateException if invoked re-entrant while a delay is already in progress
     * @throws NullPointerException if {@code unit} is {@code null}
     */
    default void delay(long duration, TimeUnit unit)
            throws InterruptedDelayException, CanceledDelayException {
        TimeUnit validatedUnit = Objects.requireNonNull(unit, "unit must not be null");
        delay(System.nanoTime(), duration, validatedUnit);
    }

    /**
     * Delays the bound thread for the specified duration relative to a start timestamp.
     *
     * <p>A non-positive duration or a start timestamp whose duration has already elapsed does not
     * wait, but the implementation still validates the call's thread and lifecycle state.
     *
     * @param startNanoTime the start timestamp in nanoseconds relative to {@link System#nanoTime()}
     * @param duration the delay duration from {@code startNanoTime}; non-positive values do not
     *     wait
     * @param unit the time unit of {@code duration}
     * @throws InterruptedDelayException if interrupted during the delay or if already in an
     *     interrupted state
     * @throws CanceledDelayException if canceled during the delay or if already in a canceled state
     * @throws WrongThreadException if called from an unauthorized thread
     * @throws IllegalStateException if invoked re-entrant while a delay is already in progress
     * @throws NullPointerException if {@code unit} is {@code null}
     */
    void delay(long startNanoTime, long duration, TimeUnit unit)
            throws InterruptedDelayException, CanceledDelayException;

    /**
     * Delays the bound thread until the specified deadline.
     *
     * <p>A deadline that has passed does not wait, but the implementation still validates the
     * calling thread and lifecycle state.
     *
     * @param deadline absolute timestamp in nanoseconds relative to {@link System#nanoTime()}
     * @throws InterruptedDelayException if interrupted during the wait or if already in an
     *     interrupted state
     * @throws CanceledDelayException if canceled during the wait or if already in a canceled state
     * @throws WrongThreadException if called from an unauthorized thread
     * @throws IllegalStateException if invoked re-entrant while a delay is already in progress
     */
    void delay(long deadline) throws InterruptedDelayException, CanceledDelayException;

    /**
     * Transitions this delayer into a sticky canceled state, waking the bound thread without
     * interrupting it if a delay is currently executing, and causing any subsequent delay calls to
     * immediately fail with {@link CanceledDelayException} until {@link #reset()} is called.
     *
     * @return {@code true} if this delayer transitioned to canceled; {@code false} if it was
     *     already canceled or interrupted
     */
    boolean cancel();

    /**
     * Resets a canceled or interrupted delayer to idle so it can be reused for subsequent delays.
     * Resetting an interrupted delayer also clears the bound thread's interrupt flag; resetting a
     * canceled delayer leaves that flag unchanged.
     *
     * @return {@code true} if the delayer was reset; {@code false} otherwise
     * @throws WrongThreadException if called from an unauthorized thread
     */
    boolean reset();
}
