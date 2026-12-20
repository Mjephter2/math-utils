package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericLimit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.DoubleSupplier;
import java.util.function.DoubleUnaryOperator;

/**
 * Asymptotes of functions of one variable: the vertical lines x = a its graph shoots up or down
 * along, and the horizontal lines y = b it settles towards as x goes to -∞ or +∞.
 *
 * <p>Limits are worked out numerically with {@code NumericLimit}, so they are accurate to about
 * 1e-9. A vertical asymptote can only be at an end of a piece of the function's domain, so a
 * function that cannot work out its domain (some quotients whose denominator is not a
 * polynomial) has none reported.
 */
public final class Asymptotes {

    /** Limits closer to 0 than this are 0: the numeric limits are only accurate to about this much. */
    static final double ZERO = 1e-9;

    private Asymptotes() {
    }

    /** Which way x goes for a horizontal asymptote. */
    public enum End {
        /** x goes to -∞. */
        LEFT,
        /** x goes to +∞. */
        RIGHT
    }

    /**
     * {@return the vertical asymptotes of a function in [from, to], smallest first: each finite
     * end a of a piece of its domain where f(x) goes to +∞ or -∞ as x approaches a from inside
     * that piece} 1/x has 0, ln(x) has 0, but (x² - 1)/(x - 1), whose graph has a hole at 1, and
     * √x, which stops at 0, have none.
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite or from is not below to
     */
    public static List<Double> verticalIn(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        if (!Double.isFinite(from) || !Double.isFinite(to) || !(from < to)) {
            throw new IllegalArgumentException("The interval needs finite bounds with from below to.");
        }
        final RealSet domain;
        try {
            domain = function.getDomain();
        } catch (UnsupportedOperationException e) {
            return List.of();
        }
        final DoubleUnaryOperator f = function::evaluate;
        final List<Double> lines = new ArrayList<>();
        for (final Range piece : domain.getIntervals()) {
            final double lower = piece.getLowerBound();
            final double upper = piece.getUpperBound();
            if (lower >= from && lower <= to && lower < upper && isInfinite(() -> NumericLimit.rightLimit(f, lower))) {
                add(lines, lower);
            }
            if (upper >= from && upper <= to && lower < upper && isInfinite(() -> NumericLimit.leftLimit(f, upper))) {
                add(lines, upper);
            }
        }
        lines.sort(null);
        return lines;
    }

    /**
     * {@return the horizontal asymptote at one end: the finite limit of f(x) as x goes to -∞
     * ({@link End#LEFT}) or +∞ ({@link End#RIGHT}), or nothing when the domain does not reach that
     * far, or f grows without bound, swings without settling, or cannot be worked out there}
     * (2x + 1)/(x - 3) has y = 2 at both ends; eˣ has y = 0 on the left and none on the right.
     * @param function the function
     * @param end which end
     * @throws NullPointerException when the function or end is null
     */
    public static OptionalDouble horizontalAt(final UnivariateFunction function, final End end) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(end, "end");
        if (!reaches(function, end)) {
            return OptionalDouble.empty();
        }
        // x = 1/t, so x → +∞ as t → 0 from above and x → -∞ as t → 0 from below.
        final DoubleUnaryOperator g = t -> function.evaluate(1 / t);
        final double limit;
        try {
            limit = end == End.RIGHT ? NumericLimit.rightLimit(g, 0) : NumericLimit.leftLimit(g, 0);
        } catch (RuntimeException e) {
            return OptionalDouble.empty();
        }
        if (!Double.isFinite(limit)) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(Math.abs(limit) < ZERO ? 0.0 : limit);
    }

    /** {@return whether the function's domain goes on to -∞ or +∞, or it cannot tell} */
    private static boolean reaches(final UnivariateFunction function, final End end) {
        final RealSet domain;
        try {
            domain = function.getDomain();
        } catch (UnsupportedOperationException e) {
            return true;
        }
        final List<Range> pieces = domain.getIntervals();
        if (pieces.isEmpty()) {
            return false;
        }
        return end == End.RIGHT
                ? pieces.get(pieces.size() - 1).getUpperBound() == Double.POSITIVE_INFINITY
                : pieces.get(0).getLowerBound() == Double.NEGATIVE_INFINITY;
    }

    private static boolean isInfinite(final DoubleSupplier limit) {
        try {
            return Double.isInfinite(limit.getAsDouble());
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void add(final List<Double> lines, final double x) {
        if (!lines.contains(x)) {
            lines.add(x);
        }
    }
}
