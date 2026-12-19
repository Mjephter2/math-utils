package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.List;

/**
 * Arithmetic on sets of real numbers, used to find the exact range of combined functions:
 * a set shifted or scaled by a number, and the set of sums a + b for a and b in two sets.
 */
final class RealSetArithmetic {

    private RealSetArithmetic() {
    }

    /** {@return the values s + shift for s in the set} */
    static RealSet shift(final RealSet set, final double shift) {
        final List<Range> intervals = new ArrayList<>();
        for (final Range interval : set.getIntervals()) {
            intervals.add(new Range(add(interval.getLowerBound(), shift), add(interval.getUpperBound(), shift),
                    interval.isIncludeLowerBound(), interval.isIncludeUpperBound()));
        }
        return RealSet.of(intervals);
    }

    /** {@return the values s · factor for s in the set; a factor of 0 gives {0} (or nothing for an empty set)} */
    static RealSet scale(final RealSet set, final double factor) {
        return map(set, factor, false);
    }

    /** {@return the values s / divisor for s in the set; the divisor is not 0} */
    static RealSet divide(final RealSet set, final double divisor) {
        return map(set, divisor, true);
    }

    private static RealSet map(final RealSet set, final double number, final boolean divide) {
        if (!divide && number == 0) {
            return set.isEmpty() ? RealSet.empty() : RealSet.ofValues(0);
        }
        final List<Range> intervals = new ArrayList<>();
        for (final Range interval : set.getIntervals()) {
            final double lower = apply(interval.getLowerBound(), number, divide);
            final double upper = apply(interval.getUpperBound(), number, divide);
            intervals.add(number > 0
                    ? new Range(lower, upper, interval.isIncludeLowerBound(), interval.isIncludeUpperBound())
                    : new Range(upper, lower, interval.isIncludeUpperBound(), interval.isIncludeLowerBound()));
        }
        return RealSet.of(intervals);
    }

    /** {@return the values a + b for a in the first set and b in the second} */
    static RealSet sum(final RealSet first, final RealSet second) {
        final List<Range> intervals = new ArrayList<>();
        for (final Range a : first.getIntervals()) {
            for (final Range b : second.getIntervals()) {
                intervals.add(new Range(add(a.getLowerBound(), b.getLowerBound()), add(a.getUpperBound(), b.getUpperBound()),
                        a.isIncludeLowerBound() && b.isIncludeLowerBound(),
                        a.isIncludeUpperBound() && b.isIncludeUpperBound()));
            }
        }
        return RealSet.of(intervals);
    }

    /**
     * a + b, where at most one is infinite (the bounds being added are both lower or both
     * upper bounds, so -∞ + ∞ never happens).
     * @throws ArithmeticException when two finite numbers add up to more than a double can hold
     */
    private static double add(final double a, final double b) {
        return finite(a + b + 0.0, a, b);
    }

    private static double apply(final double bound, final double number, final boolean divide) {
        return finite((divide ? bound / number : bound * number) + 0.0, bound, number);
    }

    private static double finite(final double result, final double a, final double b) {
        if (Double.isInfinite(result) && Double.isFinite(a) && Double.isFinite(b)) {
            throw new ArithmeticException("The range overflows: its bounds are too large for a double");
        }
        return result;
    }
}
