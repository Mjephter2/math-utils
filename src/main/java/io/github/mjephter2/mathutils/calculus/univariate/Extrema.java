package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericDomains;
import io.github.mjephter2.mathutils.internal.Steps;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Local maxima and minima (peaks and valleys) of functions of one variable.
 *
 * <p>A local extremum is where the derivative changes sign: from + to − at a maximum, from − to
 * + at a minimum. The derivative is taken exactly (symbolically) and its roots are found with
 * {@link RootFinding#rootsIn}, so the same limits apply: two extrema closer together than one of
 * its steps can be missed. Where the derivative is 0 but keeps its sign, as for x³ at 0, there is
 * no extremum. A corner where the function is defined but the derivative is not, as |x| at 0 or
 * x^(2/3) at 0, counts too when the derivative has opposite signs on its two sides. A point where the
 * function itself jumps (see {@link Jumps}) is not listed.
 */
public final class Extrema {

    private Extrema() {
    }

    /** Whether an extremum is a peak or a valley. */
    public enum Kind {
        /** A local maximum: the function rises up to it and falls after it. */
        MAXIMUM,
        /** A local minimum: the function falls down to it and rises after it. */
        MINIMUM
    }

    /**
     * A local extremum.
     *
     * @param x    where it is
     * @param y    the function's value there
     * @param kind a maximum or a minimum
     */
    public record Extremum(double x, double y, Kind kind) {
    }

    /**
     * {@return the local maxima and minima of a function in [from, to], smallest x first}
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, from is not below to, or a
     * step function has too many places to jump, as {@link Jumps#in} says
     * Any exception thrown when taking the derivative is passed on unchanged.
     */
    public static List<Extremum> localIn(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        final UnivariateFunction derivative = function.derivative();
        // Far enough from a critical point to read the derivative's sign on each side, and well
        // inside the step RootFinding.rootsIn found it in.
        final double offset = (to - from) / RootFinding.SCAN_STEPS / 100;
        final TreeSet<Double> criticalPoints = new TreeSet<>(RootFinding.rootsIn(derivative, from, to));
        for (final double corner : corners(derivative, from, to)) {
            // a root of the derivative found next to the corner is the same point
            criticalPoints.removeIf(root -> Math.abs(root - corner) < offset);
            criticalPoints.add(corner);
        }
        final RealSet domain = NumericDomains.within(function, Range.closed(from, to));
        final Set<Double> jumps = Jumps.in(function, from, to).stream().map(Jumps.Jump::x).collect(Collectors.toSet());
        final List<Extremum> extrema = new ArrayList<>();
        for (final double x : criticalPoints) {
            if (!domain.contains(x) || jumps.contains(x)) {
                continue;
            }
            final double before = signOf(derivative, x - offset);
            final double after = signOf(derivative, x + offset);
            final double y = function.evaluate(x);
            if (!Double.isFinite(y)) {
                continue;
            }
            if (before > 0 && after < 0) {
                extrema.add(new Extremum(x, y, Kind.MAXIMUM));
            } else if (before < 0 && after > 0) {
                extrema.add(new Extremum(x, y, Kind.MINIMUM));
            }
        }
        return extrema;
    }

    /**
     * {@return the ends of the derivative's domain pieces strictly inside (from, to) that the
     * derivative leaves out, such as 0 for the derivative x/|x| of |x|; none when the derivative's
     * domain is not known}
     */
    private static List<Double> corners(final UnivariateFunction derivative, final double from, final double to) {
        final RealSet slopeDomain;
        try {
            slopeDomain = Steps.in(derivative) ? NumericDomains.within(derivative, Range.closed(from, to))
                    : derivative.getDomain(Range.closed(from, to));
        } catch (UnsupportedOperationException e) {
            return List.of();
        }
        // the slope can also jump, as that of |x - ⌊x⌋ - 1/2| does at every whole number
        final List<Double> corners = new ArrayList<>(Jumps.in(derivative, from, to).stream().map(Jumps.Jump::x).toList());
        for (final Range interval : slopeDomain.getIntervals()) {
            for (final double end : new double[] {interval.getLowerBound(), interval.getUpperBound()}) {
                if (end > from && end < to && !slopeDomain.contains(end)) {
                    corners.add(end);
                }
            }
        }
        return corners;
    }

    /** {@return the sign of f(x): -1, 0 or 1, or NaN where f is not defined there} */
    private static double signOf(final UnivariateFunction function, final double x) {
        try {
            return Math.signum(function.evaluate(x));
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }
}
