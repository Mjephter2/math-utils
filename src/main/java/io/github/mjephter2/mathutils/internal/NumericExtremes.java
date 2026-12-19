package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import lombok.experimental.UtilityClass;

import java.util.List;
import java.util.function.DoubleBinaryOperator;

/**
 * Numeric (approximate) highest and lowest values of a function over a range, found by
 * evaluating it at evenly spaced points.
 *
 * <p>This is meant as a fallback for functions that have no exact max or min implemented.</p>
 *
 * <p>Behaviour:</p>
 * <ul>
 *     <li>Only points in both the range and the function's domain are evaluated, so every
 *     piece of a domain with gaps (such as x ≠ 0) is covered, and excluded points are skipped.</li>
 *     <li>Each piece is sampled every {@value #STEP}, or with wider steps when that would take
 *     more than {@value #MAX_SAMPLES} points. Included bounds are evaluated; an excluded bound is
 *     approached from inside, so the result can fall slightly short of a supremum that is not reached.</li>
 *     <li>The search starts from −∞ (for a max) or +∞ (for a min), so ranges where every value is
 *     negative, or every value is positive, give correct results.</li>
 *     <li>Values that are NaN are ignored.</li>
 * </ul>
 */
@UtilityClass
public class NumericExtremes {

    /** Distance between two consecutive sample points. */
    static final double STEP = 0.01;

    /** Most sample points evaluated in one piece of the range. */
    static final int MAX_SAMPLES = 1_000_000;

    /**
     * Approximate highest value of a function over a range.
     *
     * @param function the function
     * @param range    where to look
     * @return the highest sampled value
     * @throws ArithmeticException           if the range and the function's domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    public static double max(final UnivariateFunction function, final Range range) {
        return search(function, range, Double.NEGATIVE_INFINITY, Math::max);
    }

    /**
     * Approximate lowest value of a function over a range.
     *
     * @param function the function
     * @param range    where to look
     * @return the lowest sampled value
     * @throws ArithmeticException           if the range and the function's domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    public static double min(final UnivariateFunction function, final Range range) {
        return search(function, range, Double.POSITIVE_INFINITY, Math::min);
    }

    private static double search(final UnivariateFunction function, final Range range, final double start,
                                 final DoubleBinaryOperator better) {
        final List<Range> pieces = function.getDomain().intersection(RealSet.of(range)).getIntervals();
        if (pieces.isEmpty()) {
            throw new ArithmeticException("The function has no value in " + range);
        }
        double best = start;
        boolean found = false;
        for (final Range piece : pieces) {
            final double lower = piece.getLowerBound();
            final double upper = piece.getUpperBound();
            if (Double.isInfinite(lower) || Double.isInfinite(upper)) {
                throw new UnsupportedOperationException(
                        "Cannot sample the unbounded range " + piece + " for a max or min value");
            }
            final double width = upper - lower;
            final int intervals = (int) Math.max(1, Math.min(MAX_SAMPLES, Math.ceil(width / STEP)));
            for (int i = 0; i <= intervals; i++) {
                final double x = pointAt(piece, i, intervals);
                if (Double.isNaN(x)) {
                    continue;
                }
                final double value = function.evaluate(x);
                if (!Double.isNaN(value)) {
                    best = better.applyAsDouble(best, value);
                    found = true;
                }
            }
        }
        if (!found) {
            throw new ArithmeticException("The function has no value in " + range);
        }
        return best;
    }

    /**
     * The i-th of {@code intervals + 1} evenly spaced points of the piece. An excluded bound is
     * replaced by a point a small fraction of a step inside it; NaN means skip the point (a
     * single-point piece whose bound is excluded cannot happen, since it would be empty).
     */
    private static double pointAt(final Range piece, final int i, final int intervals) {
        final double lower = piece.getLowerBound();
        final double upper = piece.getUpperBound();
        final double width = upper - lower;
        if (width == 0) {
            return i == 0 ? lower : Double.NaN;
        }
        final double inset = width / intervals / 1000;
        if (i == 0) {
            return piece.isIncludeLowerBound() ? lower : lower + inset;
        }
        if (i == intervals) {
            return piece.isIncludeUpperBound() ? upper : upper - inset;
        }
        return lower + width * i / intervals;
    }
}
