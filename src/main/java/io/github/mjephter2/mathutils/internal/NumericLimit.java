package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;

import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.DoubleUnaryOperator;

/**
 * Numeric (approximate) limits of a function as x approaches a finite point.
 *
 * <p>This is meant as a fallback for functions that have no exact limit implemented.
 * Each side is approached along x = a ± h with h halving each step. Consecutive
 * values are combined with two rounds of Richardson extrapolation, which remove the
 * error terms proportional to h and h², until successive estimates agree. Stopping
 * early like this also avoids the loss of precision that very small h causes.</p>
 *
 * <p>Behaviour:</p>
 * <ul>
 *     <li>The function is never evaluated at the point itself, so removable
 *     discontinuities such as sin(x)/x at 0 work.</li>
 *     <li>{@link #limit} requires both one-sided limits to agree and throws an
 *     {@link ArithmeticException} when they do not (a jump).</li>
 *     <li>A side that grows without bound gives {@code +∞} or {@code −∞}. The two-sided
 *     limit is infinite only when both sides go to the same infinity.</li>
 *     <li>If the function is NaN or infinite near the point on one side (outside its
 *     domain), that side's limit does not exist and an {@link ArithmeticException}
 *     is thrown.</li>
 *     <li>If the values neither settle nor clearly diverge (for example sin(1/x) at 0),
 *     an {@link ArithmeticException} is thrown.</li>
 *     <li>Results are accurate to about 1e-9 relative error for functions that are
 *     smooth on each side of the point, and at 0 also for those that are smooth in the sixth
 *     root of x (such as √x and ∛x); for others that are not smooth (such as √(x - 1) at 1)
 *     expect about 1e-6.</li>
 * </ul>
 */
public final class NumericLimit {

    /** Relative tolerance for consecutive extrapolated values to count as converged. */
    static final double CONVERGED = 1e-9;

    /**
     * Looser relative tolerance accepted once the step size reaches its floor, for
     * functions that are not smooth at the point (their estimates converge slowly).
     */
    static final double CONVERGED_AT_FLOOR = 1e-5;

    /**
     * The limit at 0 of a function that is not smooth there is looked for again along x = ±s^6, as
     * √x = s³ and ∛x = s² are smooth in s.
     */
    private static final int STRETCH = 6;

    /** The largest relative change in the last step along x = ±h for which x = ±s^6 is tried. */
    private static final double STRETCHABLE = 1e-2;

    /**
     * How many times the last change an estimate that settles as slowly as the sixth root of x still
     * has to go: each change is 2^(-1/6) = 0.89 times the one before, and those add up to 8 times it.
     */
    private static final double STILL_TO_GO = 10;

    /** Relative tolerance for the left and right limits to count as equal. */
    static final double SIDES_AGREE = 1e-6;

    /** Smallest step, relative to max(1, |a|), before precision runs out. */
    private static final double MIN_RELATIVE_STEP = 1e-12;

    /** First step, relative to max(1, |a|). */
    private static final double FIRST_RELATIVE_STEP = 1e-1;

    /** Number of consecutive steps that must look divergent to report an infinite limit. */
    private static final int DIVERGENCE_STEPS = 8;

    /** Magnitude a side must reach before it can be reported as infinite. */
    private static final double DIVERGENCE_MAGNITUDE = 10;

    /**
     * Two-sided limit of a {@link UnivariateFunction} as x approaches {@code point}.
     *
     * @param function the function
     * @param point    the finite point approached
     * @return the limit, possibly {@code ±Infinity}
     * @throws ArithmeticException if the limit does not exist or cannot be determined
     */
    public static double limit(final UnivariateFunction function, final double point) {
        Objects.requireNonNull(function, "function must not be null");
        return limit(x -> function.evaluate(x), point);
    }

    /**
     * Two-sided limit of {@code f} as x approaches {@code point}.
     *
     * @param f     the function
     * @param point the finite point approached
     * @return the limit, possibly {@code ±Infinity}
     * @throws NullPointerException     if {@code f} is null
     * @throws IllegalArgumentException if {@code point} is not finite
     * @throws ArithmeticException      if the limit does not exist or cannot be determined
     */
    public static double limit(final DoubleUnaryOperator f, final double point) {
        final double left = leftLimit(f, point);
        final double right = rightLimit(f, point);

        if (Double.isInfinite(left) || Double.isInfinite(right)) {
            if (left == right) {
                return left;
            }
            throw new ArithmeticException(String.format(
                    "Limit at x = %s does not exist: left limit is %s, right limit is %s", point, left, right));
        }
        final double scale = Math.max(1, Math.max(Math.abs(left), Math.abs(right)));
        if (Math.abs(left - right) > SIDES_AGREE * scale) {
            throw new ArithmeticException(String.format(
                    "Limit at x = %s does not exist: left limit is %s, right limit is %s", point, left, right));
        }
        return (left + right) / 2;
    }

    /**
     * Limit of {@code f} as x approaches {@code point} from below.
     *
     * @param f     the function
     * @param point the finite point approached
     * @return the left-hand limit, possibly {@code ±Infinity}
     * @throws ArithmeticException if the left-hand limit does not exist or cannot be determined
     */
    public static double leftLimit(final DoubleUnaryOperator f, final double point) {
        return oneSided(f, point, -1);
    }

    /**
     * Limit of {@code f} as x approaches {@code point} from above.
     *
     * @param f     the function
     * @param point the finite point approached
     * @return the right-hand limit, possibly {@code ±Infinity}
     * @throws ArithmeticException if the right-hand limit does not exist or cannot be determined
     */
    public static double rightLimit(final DoubleUnaryOperator f, final double point) {
        return oneSided(f, point, +1);
    }

    private static double oneSided(final DoubleUnaryOperator f, final double point, final int direction) {
        final Estimate along = estimate(f, point, direction);
        if (along.within(CONVERGED)) {
            return along.value();
        }
        if (point == 0 && along.within(STRETCHABLE)) {
            final OptionalDouble stretched = stretched(f, direction, along);
            if (stretched.isPresent()) {
                return stretched.getAsDouble();
            }
        }
        if (along.within(CONVERGED_AT_FLOOR)) {
            return along.value();
        }
        throw new ArithmeticException(String.format("Could not determine the %s limit at x = %s: values do not settle",
                direction < 0 ? "left" : "right", point));
    }

    /**
     * {@return the limit at 0 along x = ±s^6, when the values settle there} That x comes so close to 0
     * that rounding could decide the value, so it must be no further from the last estimate along
     * x = ±h than that one still had to go.
     */
    private static OptionalDouble stretched(final DoubleUnaryOperator f, final int direction, final Estimate along) {
        final Estimate stretched;
        try {
            stretched = estimate(s -> f.applyAsDouble(direction * Math.pow(s, STRETCH)), 0, 1);
        } catch (ArithmeticException e) {
            return OptionalDouble.empty();
        }
        return stretched.within(CONVERGED) && Math.abs(stretched.value() - along.value()) <= STILL_TO_GO * along.change()
                ? OptionalDouble.of(stretched.value()) : OptionalDouble.empty();
    }

    /** The last estimate of a one-sided limit, and how far it was from the one before it. */
    private record Estimate(double value, double change) {

        /** {@return whether the last step changed the estimate by at most this much, relative to its size} */
        private boolean within(final double tolerance) {
            return this.change <= tolerance * Math.max(1, Math.abs(this.value));
        }
    }

    /** {@return the estimate once it settles, or once the step size reaches its floor} */
    private static Estimate estimate(final DoubleUnaryOperator f, final double point, final int direction) {
        Objects.requireNonNull(f, "function must not be null");
        if (!Double.isFinite(point)) {
            throw new IllegalArgumentException("Limit point must be finite, got " + point);
        }
        final String side = direction < 0 ? "left" : "right";
        final double scale = Math.max(1, Math.abs(point));
        final double minStep = MIN_RELATIVE_STEP * scale;

        double step = FIRST_RELATIVE_STEP * scale;
        double previousValue = sample(f, point + direction * step, point, side);
        double previousFirstOrder = Double.NaN;
        double previousEstimate = Double.NaN;
        double previousDelta = Double.NaN;
        int divergentSteps = 0;

        while (true) {
            step /= 2;
            final double x = point + direction * step;
            // minStep is far above the spacing of doubles near point, so x never equals point.
            final boolean atFloor = step < minStep;
            final double value = sample(f, x, point, side);
            // First round removes the error proportional to h, the second the one proportional to h².
            final double firstOrder = 2 * value - previousValue;
            final double estimate = Double.isNaN(previousFirstOrder)
                    ? firstOrder
                    : (4 * firstOrder - previousFirstOrder) / 3;

            // Divergence: values keep moving the same way without slowing down.
            final double delta = value - previousValue;
            if (!Double.isNaN(previousDelta)
                    && delta != 0
                    && Math.signum(delta) == Math.signum(previousDelta)
                    && Math.abs(delta) >= 0.99 * Math.abs(previousDelta)
                    && Math.signum(value) == Math.signum(delta)) {
                divergentSteps++;
            } else {
                divergentSteps = 0;
            }
            if (divergentSteps >= DIVERGENCE_STEPS && Math.abs(value) >= DIVERGENCE_MAGNITUDE) {
                return new Estimate(value > 0 ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY, 0);
            }

            if (!Double.isNaN(previousEstimate)) {
                final Estimate current = new Estimate(estimate, Math.abs(estimate - previousEstimate));
                if (atFloor || current.within(CONVERGED)) {
                    return current;
                }
            }

            previousValue = value;
            previousFirstOrder = firstOrder;
            previousEstimate = estimate;
            previousDelta = delta;
        }
    }

    private static double sample(final DoubleUnaryOperator f, final double x, final double point, final String side) {
        final double y = f.applyAsDouble(x);
        if (Double.isNaN(y)) {
            throw new ArithmeticException(String.format(
                    "The %s limit at x = %s does not exist: the function is undefined at x = %s", side, point, x));
        }
        if (Double.isInfinite(y)) {
            throw new ArithmeticException(String.format(
                    "The %s limit at x = %s could not be determined: the function is infinite at x = %s",
                    side, point, x));
        }
        return y;
    }

    private NumericLimit() {
    }
}
