package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;

import java.util.function.DoubleUnaryOperator;

/**
 * Tells functions with a {@link StepFunction} in them, such as x - ⌊x⌋, from the others: they jump
 * inside their domain, so methods that rely on a function being continuous there do not hold for them.
 */
public final class Steps {

    /** How many points {@link #settles} tries. */
    private static final int POINTS = 50;

    /** The first point {@link #settles} tries, and how far each is from the one before: never a whole number apart. */
    private static final double FIRST = 1e9;
    private static final double SPACING = 1e6 + (Math.sqrt(5) - 1) / 2;

    /** How near its limit, relative to the limit's size, a function must be at the points {@link #settles} tries. */
    private static final double NEAR = 1e-3;

    private Steps() {
    }

    /**
     * {@return whether the function is a step function or has one among its parts}
     * @param function the function
     */
    public static boolean in(final UnivariateFunction function) {
        return function instanceof StepFunction || NumericDomains.partsOf(function).stream().anyMatch(Steps::in);
    }

    /**
     * {@return whether a function's values stay near a limit found for it as t goes to +∞} A numeric
     * limit looks at a few regularly spaced points only. At whole numbers t, t - ⌊t⌋ is always 0, although
     * between them it keeps rising to 1; the points tried here fall all over the steps.
     * @param values the function of t
     * @param limit the limit found, which may be infinite
     */
    public static boolean settles(final DoubleUnaryOperator values, final double limit) {
        for (int i = 0; i < POINTS; i++) {
            final double value = values.applyAsDouble(FIRST + i * SPACING);
            final boolean near = Double.isInfinite(limit) ? value * Math.signum(limit) > 1
                    : Math.abs(value - limit) <= NEAR * Math.max(1, Math.abs(limit));
            if (!near) {
                return false;
            }
        }
        return true;
    }
}
