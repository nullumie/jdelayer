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

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jspecify.annotations.Nullable;

/**
 * Skeletal implementation providing a thread-safe, per-thread registry foundation for {@link
 * DelayerService} implementations.
 *
 * <p><b>Registry &amp; Lifecycle Semantics:</b>
 *
 * <ul>
 *   <li><b>Lazy Provisioning:</b> Delayers are created on demand via {@link
 *       #onProvideDelayer(Thread)} the first time a thread invokes a {@code delay} operation.
 *   <li><b>Automatic Expunging:</b> Entries bound to terminated threads ({@link Thread#isAlive()}
 *       returning {@code false}) are automatically removed during new delayer provisioning to
 *       prevent memory leaks, and cancellation is attempted on their delayers.
 *   <li><b>Cancellation vs. Release:</b> Canceling via {@link #cancel(Thread)} or {@link
 *       #cancelAll()} attempts to transition mapped delayers into a canceled state while keeping
 *       them registered. Releasing via {@link #release(Thread)} or {@link #releaseAll()} removes
 *       the delayers from the registry and attempts to cancel them. A delayer already in the
 *       interrupted state remains interrupted.
 *   <li><b>Closure Semantics:</b> Invoking {@link #close()} transitions the service into a terminal
 *       closed state, releasing all tracked delayers and attempting to cancel them. Delayers
 *       already in the interrupted state remain interrupted. Any subsequent operations (other than
 *       {@link #isClosed()} and repeated {@link #close()} calls) throw {@link
 *       IllegalStateException}.
 * </ul>
 *
 * @see DelayerService
 * @see Delayer
 */
public abstract class AbstractDelayerService implements DelayerService, AutoCloseable {

    private static final String NULL_THREAD_MSG = "thread must not be null";
    private static final String NULL_DELAYER_MSG = "onProvideDelayer must not return null";
    private static final String SHUTDOWN_MSG = "DelayerService has been closed";
    private static final String NULL_TIME_UNIT_MSG = "TimeUnit must not be null";

    private final Map<Thread, Delayer> delayers = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    /** Constructs a new {@code AbstractDelayerService}. */
    protected AbstractDelayerService() {}

    @Override
    public final boolean isClosed() {
        return closed.get();
    }

    @Override
    public final boolean isDelaying(Thread thread) {
        Delayer delayer = getDelayer(thread);
        return delayer != null && delayer.isDelaying();
    }

    @Override
    public final boolean isCanceled(Thread thread) {
        Delayer delayer = getDelayer(thread);
        return delayer != null && delayer.isCanceled();
    }

    @Override
    public final boolean isInterrupted(Thread thread) {
        Delayer delayer = getDelayer(thread);
        return delayer != null && delayer.isInterrupted();
    }

    @Override
    public final boolean hasDelayer(Thread thread) {
        ensureNotClosed();
        Objects.requireNonNull(thread, NULL_THREAD_MSG);
        return delayers.containsKey(thread);
    }

    @Override
    public final void delay(long startNanoTime, long duration, TimeUnit unit)
            throws InterruptedDelayException, CanceledDelayException {
        ensureNotClosed();
        Objects.requireNonNull(unit, NULL_TIME_UNIT_MSG);
        Thread thread = Thread.currentThread();
        Delayer delayer = getOrCreateDelayer(thread);
        delayer.delay(startNanoTime, duration, unit);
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
        Delayer delayer = getDelayer(thread);
        if (delayer == null) return false;
        return delayer.cancel();
    }

    @Override
    public final boolean cancelAll() {
        ensureNotClosed();
        boolean anyCanceled = false;
        for (Delayer delayer : delayers.values()) {
            if (delayer.cancel()) anyCanceled = true;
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
        Objects.requireNonNull(thread, NULL_THREAD_MSG);
        Delayer delayer = delayers.remove(thread);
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
     * Retrieves the active delayer for the target thread.
     *
     * @param thread the target thread
     * @return the mapped {@link Delayer}, or {@code null} if none exists
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    protected final @Nullable Delayer getDelayer(Thread thread) {
        ensureNotClosed();
        Objects.requireNonNull(thread, NULL_THREAD_MSG);
        return delayers.get(thread);
    }

    /**
     * Provisions a new delayer instance for an unmapped thread.
     *
     * <p><b>Implementation Requirements:</b> This method is invoked within a map computation step;
     * implementations must not invoke registry-mutating methods on this service reentrantly.
     *
     * @param thread the requesting thread (never {@code null})
     * @return a new non-null delayer instance bound to {@code thread}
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
