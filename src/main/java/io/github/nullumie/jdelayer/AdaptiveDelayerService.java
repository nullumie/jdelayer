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

import static io.github.nullumie.jdelayer.AdaptiveDelayerUtils.*;

/**
 * Provisions per-thread {@link AdaptiveDelayer} instances with a shared calibration profile.
 *
 * <p>Each thread's delayer calibrates its spin window independently. The initial window for each
 * delayer is {@code minSpinWindow}; delays and resets run on the calling thread, while cancellation
 * and state queries may be performed by other threads.
 *
 * @see AdaptiveDelayer
 * @see AbstractDelayerService
 */
public final class AdaptiveDelayerService extends AbstractDelayerService {

    private final long minSpinWindow;
    private final long maxSpinWindow;
    private final double spinThresholdFactor;
    private final double spinWindowDecreaseSmoothing;
    private final double spinWindowIncreaseSmoothing;

    /**
     * Constructs an open service with the specified adaptive calibration profile.
     *
     * @param minSpinWindow minimum spin-wait window in nanoseconds (must be {@code >= 0})
     * @param maxSpinWindow maximum spin-wait window in nanoseconds (must be {@code >=
     *     minSpinWindow})
     * @param spinThresholdFactor multiplier applied to the current spin window to determine when to
     *     transition from parking to spinning, within {@code [0.0, 1.0]}
     * @param spinWindowDecreaseSmoothing exponential smoothing factor applied when observed OS
     *     jitter is lower than the current spin window, within {@code [0.0, 1.0]}
     * @param spinWindowIncreaseSmoothing exponential smoothing factor applied when observed OS
     *     jitter is greater than or equal to the current spin window, within {@code [0.0, 1.0]}
     * @throws IllegalArgumentException if {@code minSpinWindow} is negative, {@code maxSpinWindow}
     *     is less than {@code minSpinWindow}, or any factor is outside {@code [0.0, 1.0]} or is
     *     {@code NaN}
     */
    public AdaptiveDelayerService(
            long minSpinWindow,
            long maxSpinWindow,
            double spinThresholdFactor,
            double spinWindowDecreaseSmoothing,
            double spinWindowIncreaseSmoothing) {
        this.minSpinWindow = validateMinSpinWindow(minSpinWindow);
        this.maxSpinWindow = validateMaxSpinWindow(this.minSpinWindow, maxSpinWindow);
        this.spinThresholdFactor = validateFactorRange(spinThresholdFactor);
        this.spinWindowDecreaseSmoothing = validateFactorRange(spinWindowDecreaseSmoothing);
        this.spinWindowIncreaseSmoothing = validateFactorRange(spinWindowIncreaseSmoothing);
    }

    /**
     * Returns the minimum spin-wait window in nanoseconds.
     *
     * @return the minimum spin window
     */
    public long getMinSpinWindow() {
        return minSpinWindow;
    }

    /**
     * Returns the maximum spin-wait window in nanoseconds.
     *
     * @return the maximum spin window
     */
    public long getMaxSpinWindow() {
        return maxSpinWindow;
    }

    /**
     * Returns the multiplier used to determine when parking transitions to spinning.
     *
     * @return the threshold factor
     */
    public double getSpinThresholdFactor() {
        return spinThresholdFactor;
    }

    /**
     * Returns the smoothing factor used when the observed park overshoot is below the current spin
     * window.
     *
     * @return the decrease smoothing coefficient
     */
    public double getSpinWindowDecreaseSmoothing() {
        return spinWindowDecreaseSmoothing;
    }

    /**
     * Returns the smoothing factor used when the observed park overshoot is at least the current
     * spin window.
     *
     * @return the increase smoothing coefficient
     */
    public double getSpinWindowIncreaseSmoothing() {
        return spinWindowIncreaseSmoothing;
    }

    /**
     * Returns the current calibrated spin-wait window in nanoseconds for the specified thread.
     *
     * @param thread the target thread
     * @return the active spin window in nanoseconds, or {@code 0} if no adaptive delayer is
     *     registered for {@code thread}
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalStateException if this service is closed
     */
    public long getSpinWindow(Thread thread) {
        Delayer delayer = getDelayer(thread);
        if (delayer instanceof AdaptiveDelayer adaptiveDelayer) {
            return adaptiveDelayer.getSpinWindow();
        }
        return 0;
    }

    /**
     * Returns a string representation containing the shared calibration settings.
     *
     * @return the string representation
     */
    @Override
    public String toString() {
        return "AdaptiveDelayerService["
                + "minSpinWindow="
                + minSpinWindow
                + ", maxSpinWindow="
                + maxSpinWindow
                + ", spinThresholdFactor="
                + spinThresholdFactor
                + ", spinWindowDecreaseSmoothing="
                + spinWindowDecreaseSmoothing
                + ", spinWindowIncreaseSmoothing="
                + spinWindowIncreaseSmoothing
                + ']';
    }

    @Override
    protected Delayer onProvideDelayer(Thread thread) {
        return new AdaptiveDelayer(
                thread,
                minSpinWindow,
                maxSpinWindow,
                spinThresholdFactor,
                spinWindowDecreaseSmoothing,
                spinWindowIncreaseSmoothing);
    }
}
