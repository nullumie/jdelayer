/**
 * Provides thread-bound delay primitives and per-thread delay services.
 *
 * <p>{@link Delayer} defines delay and lifecycle operations, while {@link DelayerService} manages
 * one delayer per calling thread. Implementations provide adaptive park/spin, standard park, and
 * spin-wait strategies.
 *
 * <p>Types and members are non-null by default under {@link org.jspecify.annotations.NullMarked},
 * unless explicitly annotated with {@link org.jspecify.annotations.Nullable}.
 */
@NullMarked
package io.github.nullumie.jdelayer;

import org.jspecify.annotations.NullMarked;
