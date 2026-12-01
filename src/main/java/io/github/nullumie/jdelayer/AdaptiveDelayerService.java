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
 * A {@link DelayerService} implementation that provisions per-thread {@link AdaptiveDelayer}
 * instances configured with a shared adaptive calibration profile.
 *
 * @see AdaptiveDelayer
 * @see AbstractDelayerService
 */
public final class AdaptiveDelayerService extends AbstractDelayerService {

    private final long minSpinWindow;
    private final long maxSpinWindow;
    private final double spinThresholdFactor;
    private final double resolutionDecreaseSmoothing;
    private final double resolutionIncreaseSmoothing;

    /**
     * Constructs an {@code AdaptiveDelayerService} with the specified calibration profile.
     *
     * @param minSpinWindow minimum spin-wait window in nanoseconds (must be {@code >= 0})
     * @param maxSpinWindow maximum spin-wait window in nanoseconds (must be {@code >=
     *     minSpinWindow})
     * @param spinThresholdFactor multiplier applied to the current spin window to determine when to
     *     transition from parking to spinning (must be within {@code [0.0, 1.0]})
     * @param resolutionDecreaseSmoothing exponential smoothing factor applied when observed OS
     *     jitter is lower than the current spin window (must be within {@code [0.0, 1.0]})
     * @param resolutionIncreaseSmoothing exponential smoothing factor applied when observed OS
     *     jitter is greater than or equal to the current spin window (must be within {@code [0.0,
     *     1.0]})
     * @throws IllegalArgumentException if any parameter falls outside its valid range or is {@code
     *     NaN}
     */
    public AdaptiveDelayerService(
            long minSpinWindow,
            long maxSpinWindow,
            double spinThresholdFactor,
            double resolutionDecreaseSmoothing,
            double resolutionIncreaseSmoothing) {
        this.minSpinWindow = AdaptiveDelayer.validateMinSpinWindow(minSpinWindow);
        this.maxSpinWindow = AdaptiveDelayer.validateMaxSpinWindow(minSpinWindow, maxSpinWindow);
        this.spinThresholdFactor = AdaptiveDelayer.validateFactorRange(spinThresholdFactor);
        this.resolutionDecreaseSmoothing =
                AdaptiveDelayer.validateFactorRange(resolutionDecreaseSmoothing);
        this.resolutionIncreaseSmoothing =
                AdaptiveDelayer.validateFactorRange(resolutionIncreaseSmoothing);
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
     * Returns the spin threshold factor coefficient.
     *
     * @return the threshold factor
     */
    public double getSpinThresholdFactor() {
        return spinThresholdFactor;
    }

    /**
     * Returns the downward scaling smoothing coefficient.
     *
     * @return the decrease smoothing coefficient
     */
    public double getResolutionDecreaseSmoothing() {
        return resolutionDecreaseSmoothing;
    }

    /**
     * Returns the upward scaling smoothing coefficient.
     *
     * @return the increase smoothing coefficient
     */
    public double getResolutionIncreaseSmoothing() {
        return resolutionIncreaseSmoothing;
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

    @Override
    protected Delayer onProvideDelayer(Thread thread) {
        return new AdaptiveDelayer(
                thread,
                minSpinWindow,
                maxSpinWindow,
                spinThresholdFactor,
                resolutionDecreaseSmoothing,
                resolutionIncreaseSmoothing);
    }

    @Override
    public String toString() {
        return "AdaptiveDelayerService["
                + "minSpinWindow="
                + minSpinWindow
                + ", maxSpinWindow="
                + maxSpinWindow
                + ", spinThresholdFactor="
                + spinThresholdFactor
                + ", resolutionDecreaseSmoothing="
                + resolutionDecreaseSmoothing
                + ", resolutionIncreaseSmoothing="
                + resolutionIncreaseSmoothing
                + ']';
    }
}
