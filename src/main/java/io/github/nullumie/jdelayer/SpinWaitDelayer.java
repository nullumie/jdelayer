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

/**
 * A {@link Delayer} implementation that busy-waits using {@link Thread#onSpinWait()}.
 *
 * <p><b>Performance Note:</b> Because this implementation never parks or yields the thread, it
 * consumes full CPU core bandwidth for the entire delay duration. It is intended for ultra-short,
 * low-latency delays where OS scheduler wakeup overhead is unacceptable.
 *
 * @see AbstractDelayer
 * @see Delayer
 */
public final class SpinWaitDelayer extends AbstractDelayer {

    /**
     * Constructs a new {@code SpinWaitDelayer} bound to the specified thread.
     *
     * @param thread the authorized target thread
     * @throws NullPointerException if {@code thread} is {@code null}
     */
    public SpinWaitDelayer(Thread thread) {
        super(thread);
    }

    @Override
    protected void onDelay(long deadline) {
        Thread.onSpinWait();
    }
}
