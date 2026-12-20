package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Local maxima and minima (peaks and valleys) of functions of one variable.
 *
 * <p>A local extremum is where the derivative changes sign: from + to − at a maximum, from − to
 * + at a minimum. The derivative is taken exactly (symbolically) and its roots are found with
 * {@link RootFinding#rootsIn}, so the same limits apply: two extrema closer together than one of
 * its steps can be missed. Where the derivative is 0 but keeps its sign, as for x³ at 0, there is
 * no extremum. A corner where the derivative is not defined, as for |x| at 0, is not reported.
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
     * @throws IllegalArgumentException when a bound is not finite or from is not below to
     * Any exception thrown when taking the derivative is passed on unchanged.
     */
    public static List<Extremum> localIn(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        final UnivariateFunction derivative = function.derivative();
        final List<Double> criticalPoints = RootFinding.rootsIn(derivative, from, to);
        // Far enough from a critical point to read the derivative's sign on each side, and well
        // inside the step RootFinding.rootsIn found it in.
        final double offset = (to - from) / RootFinding.SCAN_STEPS / 100;
        final RealSet domain = function.getDomain(Range.closed(from, to));
        final List<Extremum> extrema = new ArrayList<>();
        for (final double x : criticalPoints) {
            if (!domain.contains(x)) {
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

    /** {@return the sign of f(x): -1, 0 or 1, or NaN where f is not defined there} */
    private static double signOf(final UnivariateFunction function, final double x) {
        try {
            return Math.signum(function.evaluate(x));
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }
}
