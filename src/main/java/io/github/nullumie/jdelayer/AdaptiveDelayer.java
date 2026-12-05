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

import java.util.concurrent.locks.LockSupport;

/**
 * High-precision {@link Delayer} implementation using an adaptive hybrid park/spin-wait algorithm.
 *
 * <p>To balance CPU efficiency with sub-millisecond timing accuracy, this implementation parks the
 * bound thread via {@link LockSupport#parkNanos(long)} for the bulk of the delay duration while
 * reserving a dynamic spin-wait tail ({@link Thread#onSpinWait()}) to absorb operating system
 * scheduler wakeup jitter. The spin window starts at {@code minSpinWindow} and is continuously
 * calibrated within {@code [minSpinWindow, maxSpinWindow]} using an asymmetric exponential moving
 * average (EMA) of bounded park overshoot.
 *
 * @see AbstractDelayer
 * @see Delayer
 */
public final class AdaptiveDelayer extends AbstractDelayer {

    private final long minSpinWindow;
    private final long maxSpinWindow;
    private final double spinThresholdFactor;
    private final double spinWindowDecreaseSmoothing;
    private final double spinWindowIncreaseSmoothing;
    private volatile long spinWindow;

    /**
     * Constructs an {@code AdaptiveDelayer} bound to the specified thread.
     *
     * @param thread the authorized target thread
     * @param minSpinWindow minimum spin-wait window in nanoseconds (must be {@code >= 0})
     * @param maxSpinWindow maximum spin-wait window in nanoseconds (must be {@code >=
     *     minSpinWindow})
     * @param spinThresholdFactor multiplier applied to the current spin window to determine when to
     *     transition from parking to spinning (must be within {@code [0.0, 1.0]})
     * @param spinWindowDecreaseSmoothing exponential smoothing factor applied when observed OS
     *     jitter is lower than the current spin window (must be within {@code [0.0, 1.0]})
     * @param spinWindowIncreaseSmoothing exponential smoothing factor applied when observed OS
     *     jitter is greater than or equal to the current spin window (must be within {@code [0.0,
     *     1.0]})
     * @throws NullPointerException if {@code thread} is {@code null}
     * @throws IllegalArgumentException if any numeric parameter falls outside its valid range or is
     *     {@code NaN}
     */
    public AdaptiveDelayer(
            Thread thread,
            long minSpinWindow,
            long maxSpinWindow,
            double spinThresholdFactor,
            double spinWindowDecreaseSmoothing,
            double spinWindowIncreaseSmoothing) {
        super(thread);
        this.minSpinWindow = validateMinSpinWindow(minSpinWindow);
        this.maxSpinWindow = validateMaxSpinWindow(minSpinWindow, maxSpinWindow);
        this.spinThresholdFactor = validateFactorRange(spinThresholdFactor);
        this.spinWindowDecreaseSmoothing = validateFactorRange(spinWindowDecreaseSmoothing);
        this.spinWindowIncreaseSmoothing = validateFactorRange(spinWindowIncreaseSmoothing);
        this.spinWindow = this.minSpinWindow;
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
    public double getSpinWindowDecreaseSmoothing() {
        return spinWindowDecreaseSmoothing;
    }

    /**
     * Returns the upward scaling smoothing coefficient.
     *
     * @return the increase smoothing coefficient
     */
    public double getSpinWindowIncreaseSmoothing() {
        return spinWindowIncreaseSmoothing;
    }

    /**
     * Returns the current calibrated spin-wait window in nanoseconds.
     *
     * @return the active spin window
     */
    public long getSpinWindow() {
        return spinWindow;
    }

    @Override
    protected void onDelay(long deadline) {
        long now = System.nanoTime();
        long minSpinWindow = this.minSpinWindow;
        long maxSpinWindow = this.maxSpinWindow;
        long currentSpinWindow = this.spinWindow;
        long timeoutRemainingTime = deadline - now;
        long dynamicSpinWindow =
                Math.max(minSpinWindow, (long) (currentSpinWindow * spinThresholdFactor));

        if (timeoutRemainingTime <= dynamicSpinWindow) {
            Thread.onSpinWait();
            return;
        }

        long windowReserve = Math.clamp(currentSpinWindow, dynamicSpinWindow, timeoutRemainingTime);
        long requestedParkNanos = timeoutRemainingTime - windowReserve;

        if (requestedParkNanos > 0) {
            long parkStart = System.nanoTime();
            LockSupport.parkNanos(requestedParkNanos);
            if (isCanceled() || isInterrupted()) {
                return;
            }
            long actualWakeup = System.nanoTime();
            long actualParkDuration = actualWakeup - parkStart;
            long osJitter = actualParkDuration - requestedParkNanos;

            if (osJitter >= 0) {
                long boundedJitter = Math.min(osJitter, maxSpinWindow);
                double smoothing =
                        (boundedJitter < currentSpinWindow)
                                ? spinWindowDecreaseSmoothing
                                : spinWindowIncreaseSmoothing;
                long nextSpinWindow =
                        (long) (currentSpinWindow * (1 - smoothing) + boundedJitter * smoothing);
                this.spinWindow = Math.clamp(nextSpinWindow, minSpinWindow, maxSpinWindow);
            }
        } else {
            Thread.onSpinWait();
        }
    }

    @Override
    public String toString() {
        return "AdaptiveDelayer["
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
                + ", spinWindow="
                + spinWindow
                + ']';
    }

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
