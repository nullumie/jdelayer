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
 * Delays by busy-waiting with {@link Thread#onSpinWait()}.
 *
 * <p>This implementation does not park or yield the bound thread, so it can consume a full CPU core
 * for the delay's duration. It is intended for very short delays where scheduler wakeup overhead is
 * more costly than CPU usage.
 *
 * @see AbstractDelayer
 * @see Delayer
 */
public final class SpinWaitDelayer extends AbstractDelayer {

    /**
     * Constructs an idle delayer bound to the specified thread.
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
