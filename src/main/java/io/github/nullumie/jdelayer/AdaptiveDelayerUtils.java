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

final class AdaptiveDelayerUtils {

    private AdaptiveDelayerUtils() {}

    static long validateMinSpinWindow(long minSpinWindow) {
        if (minSpinWindow >= 0) return minSpinWindow;
        throw new IllegalArgumentException(
                "Invalid min spin window: Value cannot be negative. Provided: " + minSpinWindow);
    }

    static long validateMaxSpinWindow(long minSpinWindow, long maxSpinWindow) {
        if (maxSpinWindow >= minSpinWindow) return maxSpinWindow;
        throw new IllegalArgumentException(
                "Invalid spin window range: Max spin window ("
                        + maxSpinWindow
                        + ") cannot be smaller than min spin window ("
                        + minSpinWindow
                        + ").");
    }

    static double validateFactorRange(double factor) {
        if (factor >= 0.0d && factor <= 1.0d) return factor;
        throw new IllegalArgumentException(
                "Invalid factor: Value must be within the range [0.0, 1.0] (inclusive). Provided: "
                        + factor);
    }
}
