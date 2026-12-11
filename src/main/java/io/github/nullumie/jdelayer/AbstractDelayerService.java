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

import static io.github.nullumie.jdelayer.DelayerUtils.validateThread;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jspecify.annotations.Nullable;

/**
 * Provides a thread-safe, per-thread registry for {@link DelayerService} implementations.
 *
 * <p>Delayers are provisioned lazily when a thread first requests a delay. When a missing delayer
 * is provisioned, entries belonging to terminated threads are removed and cancellation is
 * attempted. {@link #cancel(Thread)} and {@link #cancelAll()} keep registered delayers, whereas
 * {@link #release(Thread)} and {@link #releaseAll()} remove them and attempt cancellation.
 *
 * <p>{@link #close()} is idempotent, releases all registered delayers, and attempts to cancel them.
 * Once closed, all operations except {@link #isClosed()} and repeated calls to {@link #close()}
 * throw {@link IllegalStateException}.
 *
 * @see DelayerService
 * @see Delayer
 */
public abstract class AbstractDelayerService implements DelayerService, AutoCloseable {

    private static final String NULL_DELAYER_MSG = "onProvideDelayer must not return null";
    private static final String SHUTDOWN_MSG = "DelayerService has been closed";
    private static final String NULL_TIME_UNIT_MSG = "TimeUnit must not be null";

    private final Map<Thread, Delayer> delayers = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    /** Constructs an open service with no registered delayers. */
    protected AbstractDelayerService() {}

    @Override
    public final boolean isClosed() {
        return closed.get();
    }

    @Override
    public final boolean isDelaying(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        Delayer delayer = getDelayer(validatedThread);
        return delayer != null && delayer.isDelaying();
    }

    @Override
    public final boolean isCanceled(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        Delayer delayer = getDelayer(validatedThread);
        return delayer != null && delayer.isCanceled();
    }

    @Override
    public final boolean isInterrupted(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        Delayer delayer = getDelayer(validatedThread);
        return delayer != null && delayer.isInterrupted();
    }

    @Override
    public final boolean hasDelayer(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        return delayers.containsKey(validatedThread);
    }

    @Override
    public final void delay(long startNanoTime, long duration, TimeUnit unit)
            throws InterruptedDelayException, CanceledDelayException {
        ensureNotClosed();
        TimeUnit validatedUnit = Objects.requireNonNull(unit, NULL_TIME_UNIT_MSG);
        Thread thread = Thread.currentThread();
        Delayer delayer = getOrCreateDelayer(thread);
        delayer.delay(startNanoTime, duration, validatedUnit);
    }

    @Override
    public final void delay(long deadline)
            throws InterruptedDelayException, CanceledDelayException {
        Thread thread = Thread.currentThread();
        Delayer delayer = getOrCreateDelayer(thread);
        delayer.delay(deadline);
    }

    @Override
    public final boolean cancel(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        Delayer delayer = getDelayer(validatedThread);
        if (delayer == null) return false;
        return delayer.cancel();
    }

    @Override
    public final boolean cancelAll() {
        ensureNotClosed();
        boolean anyCanceled = false;
        for (Delayer delayer : delayers.values()) {
            if (delayer.cancel()) {
                anyCanceled = true;
            }
        }
        return anyCanceled;
    }

    @Override
    public final boolean reset() {
        Delayer delayer = getDelayer(Thread.currentThread());
        if (delayer == null) return false;
        return delayer.reset();
    }

    @Override
    public final boolean release(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        Delayer delayer = delayers.remove(validatedThread);
        if (delayer == null) return false;
        delayer.cancel();
        return true;
    }

    @Override
    public final boolean releaseAll() {
        ensureNotClosed();
        return releaseAllInternal();
    }

    @Override
    public final void close() {
        if (!closed.compareAndSet(false, true)) return;
        releaseAllInternal();
    }

    /**
     * Returns the delayer currently registered for the specified thread, if any.
     *
     * @param thread the target thread
     * @return the mapped {@link Delayer}, or {@code null} if none exists
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    protected final @Nullable Delayer getDelayer(Thread thread) {
        ensureNotClosed();
        Thread validatedThread = validateThread(thread);
        return delayers.get(validatedThread);
    }

    /**
     * Creates a delayer for a thread that does not currently have one registered.
     *
     * <p>This method runs on the thread requesting the delay as part of a concurrent-map
     * computation. Keep the implementation short because concurrent map updates may be delayed
     * while it runs.
     *
     * <p><b>Implementation requirements:</b> The returned delayer must be bound to {@code thread}.
     * Implementations must not invoke registry-mutating methods on this service from this method.
     *
     * @param thread the thread requesting the delay
     * @return a delayer bound to {@code thread}
     * @throws NullPointerException if the implementation returns {@code null}
     */
    protected abstract Delayer onProvideDelayer(Thread thread);

    private Delayer getOrCreateDelayer(Thread thread) {
        ensureNotClosed();
        Delayer delayer = delayers.get(thread);
        if (delayer == null) {
            expungeTerminatedThreads();
            delayer = delayers.computeIfAbsent(thread, this::provisionDelayer);
        }
        if (closed.get()) {
            delayers.remove(thread, delayer);
            delayer.cancel();
            throw new IllegalStateException(SHUTDOWN_MSG);
        }
        return delayer;
    }

    private Delayer provisionDelayer(Thread thread) {
        ensureNotClosed();
        return Objects.requireNonNull(onProvideDelayer(thread), NULL_DELAYER_MSG);
    }

    private void expungeTerminatedThreads() {
        for (Thread registered : delayers.keySet()) {
            if (!registered.isAlive()) {
                Delayer stale = delayers.remove(registered);
                if (stale != null) stale.cancel();
            }
        }
    }

    private boolean releaseAllInternal() {
        boolean releasedAny = false;
        for (Thread thread : delayers.keySet()) {
            Delayer delayer = delayers.remove(thread);
            if (delayer != null) {
                delayer.cancel();
                releasedAny = true;
            }
        }
        return releasedAny;
    }

    private void ensureNotClosed() {
        if (!closed.get()) return;
        throw new IllegalStateException(SHUTDOWN_MSG);
    }
}
