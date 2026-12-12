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
 * attempted. Cancellation requests made during provisioning are applied when the delayer is
 * registered. Release requests made during provisioning cancel the pending delayer without
 * registering it. {@link #cancel(Thread)} and {@link #cancelAll()} keep registered delayers,
 * whereas {@link #release(Thread)} and {@link #releaseAll()} remove them and attempt cancellation.
 *
 * <p>{@link #close()} is idempotent, releases all registered delayers, prevents pending delayers
 * from being registered, and attempts to cancel them. Once closed, all operations except {@link
 * #isClosed()} and repeated calls to {@link #close()} throw {@link IllegalStateException}.
 *
 * @see DelayerService
 * @see Delayer
 */
public abstract class AbstractDelayerService implements DelayerService, AutoCloseable {

    private static final class PendingDelayer {

        private @Nullable Delayer delayer;
        private boolean cancellationRequested;
        private boolean releaseRequested;
        private boolean registered;

        private synchronized boolean cancel() {
            if (delayer != null) return delayer.cancel();
            if (cancellationRequested) return false;
            cancellationRequested = true;
            return true;
        }

        private synchronized boolean release() {
            if (releaseRequested) return false;
            releaseRequested = true;
            if (delayer != null) delayer.cancel();
            return true;
        }

        private synchronized void setDelayer(Delayer delayer) {
            this.delayer = delayer;
            if (cancellationRequested || releaseRequested) delayer.cancel();
        }

        private synchronized boolean register() {
            if (releaseRequested) return false;
            registered = true;
            return true;
        }

        private synchronized boolean isRegistered() {
            return registered;
        }

        private synchronized @Nullable Delayer getDelayer() {
            return registered && !releaseRequested ? delayer : null;
        }

        private synchronized Delayer getProvisionedDelayer() {
            if (delayer == null) throw new IllegalStateException(NULL_DELAYER_MSG);
            return delayer;
        }
    }

    private static final String NULL_DELAYER_MSG = "onProvideDelayer must not return null";
    private static final String SHUTDOWN_MSG = "DelayerService has been closed";
    private static final String NULL_TIME_UNIT_MSG = "TimeUnit must not be null";

    private final Map<Thread, PendingDelayer> delayers = new ConcurrentHashMap<>();
    private final Map<Thread, PendingDelayer> provisioning = new ConcurrentHashMap<>();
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
        return getDelayer(validatedThread) != null;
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
        if (delayer != null) return delayer.cancel();
        PendingDelayer pending = provisioning.get(validatedThread);
        if (pending != null) return pending.cancel();
        delayer = getDelayer(validatedThread);
        return delayer != null && delayer.cancel();
    }

    @Override
    public final boolean cancelAll() {
        ensureNotClosed();
        boolean anyCanceled = false;
        for (PendingDelayer pendingDelayer : delayers.values()) {
            if (pendingDelayer.cancel()) {
                anyCanceled = true;
            }
        }
        for (PendingDelayer pending : provisioning.values()) {
            if (pending.cancel()) {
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
        PendingDelayer pending = provisioning.get(validatedThread);
        boolean releasedPending = pending != null && pending.release();
        PendingDelayer registered = delayers.get(validatedThread);
        if (pending != null
                && !pending.isRegistered()
                && (registered == null
                        || registered == pending
                        || registered.getDelayer() == null)) {
            return releasedPending;
        }
        PendingDelayer removed = delayers.remove(validatedThread);
        if (removed == null) return releasedPending;
        removed.release();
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
        PendingDelayer pending = delayers.get(validatedThread);
        return pending == null ? null : pending.getDelayer();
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
        PendingDelayer newPending = new PendingDelayer();
        PendingDelayer existingPending = provisioning.putIfAbsent(thread, newPending);
        PendingDelayer pending = existingPending == null ? newPending : existingPending;
        try {
            PendingDelayer registered = delayers.get(thread);
            if (registered == null) {
                expungeTerminatedThreads();
                registered =
                        delayers.computeIfAbsent(
                                thread, ignored -> provisionDelayer(thread, pending));
                if (registered == pending && !pending.register()) {
                    delayers.remove(thread, pending);
                }
            }
            Delayer delayer = registered.getProvisionedDelayer();
            if (closed.get()) {
                delayers.remove(thread, registered);
                registered.release();
                throw new IllegalStateException(SHUTDOWN_MSG);
            }
            return delayer;
        } finally {
            provisioning.remove(thread, pending);
        }
    }

    private PendingDelayer provisionDelayer(Thread thread, PendingDelayer pending) {
        ensureNotClosed();
        Delayer delayer = Objects.requireNonNull(onProvideDelayer(thread), NULL_DELAYER_MSG);
        pending.setDelayer(delayer);
        return pending;
    }

    private void expungeTerminatedThreads() {
        for (Thread registered : delayers.keySet()) {
            if (!registered.isAlive()) {
                PendingDelayer stale = delayers.remove(registered);
                if (stale != null) stale.release();
            }
        }
    }

    private boolean releaseAllInternal() {
        boolean releasedAny = false;
        for (PendingDelayer pending : provisioning.values()) {
            if (pending.release()) {
                releasedAny = true;
            }
        }
        for (Thread thread : delayers.keySet()) {
            PendingDelayer pending = delayers.remove(thread);
            if (pending != null) {
                pending.release();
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
