/**
 * JDelayer is a lightweight, high-precision thread delaying utility for Java.
 *
 * <p>This module exports {@code io.github.nullumie.jdelayer}, providing thread-confined {@code
 * Delayer} primitives and centralized {@code DelayerService} management with adaptive
 * park/spin-wait, standard OS parking, and busy-wait strategies.
 */
module io.github.nullumie.jdelayer {
    exports io.github.nullumie.jdelayer;

    requires static org.jspecify;
}
