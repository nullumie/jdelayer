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
 * A {@link DelayerService} implementation that provisions per-thread {@link StandardParkDelayer}
 * instances.
 *
 * @see StandardParkDelayer
 * @see AbstractDelayerService
 */
public final class StandardParkDelayerService extends AbstractDelayerService {

    /** Constructs a new {@code StandardParkDelayerService}. */
    public StandardParkDelayerService() {
        super();
    }

    @Override
    protected Delayer onProvideDelayer(Thread thread) {
        return new StandardParkDelayer(thread);
    }
}
