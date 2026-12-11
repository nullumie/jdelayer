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

import java.io.Serial;

/**
 * Indicates that a delay was canceled or was attempted while its {@link Delayer} was canceled.
 *
 * <p>Cancellation does not set the bound thread's interrupt status. The canceled state remains in
 * effect until the delayer is reset.
 *
 * @see Delayer#cancel()
 * @see DelayerService#cancel(Thread)
 */
public class CanceledDelayException extends InterruptedException {

    @Serial private static final long serialVersionUID = 1L;

    /**
     * Constructs a new {@code CanceledDelayException} with the specified detail message.
     *
     * @param message the detail message
     */
    public CanceledDelayException(String message) {
        super(message);
    }
}
