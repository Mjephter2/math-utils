package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;

import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

/**
 * Numeric (approximate) definite integration using adaptive Simpson's rule.
 *
 * <p>This is meant as a fallback for functions that have no closed-form antiderivative
 * implemented yet. The interval is split in half recursively until the Simpson estimate
 * on each piece agrees with the estimate on its two halves to within the requested
 * tolerance.</p>
 *
 * <p>Behaviour:</p>
 * <ul>
 *     <li>Equal bounds give {@code 0}.</li>
 *     <li>Reversed bounds ({@code lowerBound > upperBound}) give the negated integral,
 *     following the usual convention.</li>
 *     <li>Bounds must be finite, and their difference must fit in a double: improper
 *     integrals are not supported yet.</li>
 *     <li>If the integrand returns NaN or an infinite value at any sample point, an
 *     {@link ArithmeticException} is thrown, since the integral cannot be trusted
 *     (for example, a singularity such as {@code 1/x} at {@code 0}).</li>
 *     <li>Every interval is split at least {@link #MIN_DEPTH} times, so narrow features
 *     between the first sample points are not missed.</li>
 *     <li>The tolerance is raised to {@link #RELATIVE_TOLERANCE} times a first estimate of the
 *     integral of |f| when that is larger: a large integral, such as one of 10^6 x^6, cannot
 *     be summed to an absolute error of 10^-10 in doubles, and halving on towards it would
 *     only take longer.</li>
 *     <li>If an interval is still not accurate enough after {@code maxDepth} halvings
 *     (as happens around a jump discontinuity), its best estimate is kept.</li>
 * </ul>
 */
public final class NumericIntegration {

    /** Default absolute error tolerance. */
    public static final double DEFAULT_TOLERANCE = 1e-10;

    /** Default maximum number of times an interval may be halved. */
    public static final int DEFAULT_MAX_DEPTH = 50;

    /**
     * The error, relative to a first estimate of the integral of |f|, that is accurate enough
     * whatever the absolute tolerance: about a thousand times the precision of a double.
     */
    public static final double RELATIVE_TOLERANCE = 1e-13;

    /** Number of halvings always performed before the error check is trusted. */
    public static final int MIN_DEPTH = 4;

    /**
     * Integrates a {@link UnivariateFunction} over [lowerBound, upperBound] with the default tolerance.
     *
     * @param function   the function to integrate
     * @param lowerBound lower bound of integration
     * @param upperBound upper bound of integration
     * @return the approximate value of the definite integral
     */
    public static double integrate(final UnivariateFunction function, final double lowerBound, final double upperBound) {
        Objects.requireNonNull(function, "function must not be null");
        return integrate(x -> function.evaluate(x), lowerBound, upperBound);
    }

    /**
     * Integrates {@code f} over [lowerBound, upperBound] with the default tolerance and depth.
     *
     * @param f          the integrand
     * @param lowerBound lower bound of integration
     * @param upperBound upper bound of integration
     * @return the approximate value of the definite integral
     */
    public static double integrate(final DoubleUnaryOperator f, final double lowerBound, final double upperBound) {
        return integrate(f, lowerBound, upperBound, DEFAULT_TOLERANCE, DEFAULT_MAX_DEPTH);
    }

    /**
     * Integrates {@code f} over [lowerBound, upperBound].
     *
     * @param f          the integrand
     * @param lowerBound lower bound of integration (finite)
     * @param upperBound upper bound of integration (finite)
     * @param tolerance  target absolute error, must be finite and greater than 0
     * @param maxDepth   maximum number of halvings, must be at least {@link #MIN_DEPTH}
     * @return the approximate value of the definite integral
     * @throws NullPointerException     if {@code f} is null
     * @throws IllegalArgumentException if a bound is not finite, or tolerance or maxDepth is invalid
     * @throws ArithmeticException      if the integrand is NaN or infinite at a sample point
     */
    public static double integrate(
            final DoubleUnaryOperator f,
            final double lowerBound,
            final double upperBound,
            final double tolerance,
            final int maxDepth) {
        Objects.requireNonNull(f, "integrand must not be null");
        if (!Double.isFinite(lowerBound) || !Double.isFinite(upperBound)) {
            throw new IllegalArgumentException(
                    "Integration bounds must be finite, got [" + lowerBound + ", " + upperBound + "]");
        }
        if (!Double.isFinite(tolerance) || tolerance <= 0) {
            throw new IllegalArgumentException("Tolerance must be a finite positive number, got " + tolerance);
        }
        if (maxDepth < MIN_DEPTH) {
            throw new IllegalArgumentException("maxDepth must be at least " + MIN_DEPTH + ", got " + maxDepth);
        }

        if (lowerBound == upperBound) {
            return 0.0;
        }
        if (lowerBound > upperBound) {
            return -integrate(f, upperBound, lowerBound, tolerance, maxDepth);
        }

        if (!Double.isFinite(upperBound - lowerBound)) {
            throw new IllegalArgumentException(
                    "Integration interval is too wide to represent: [" + lowerBound + ", " + upperBound + "]");
        }

        final double a = lowerBound;
        final double b = upperBound;
        final double m = midpoint(a, b);
        final double fa = sample(f, a);
        final double fm = sample(f, m);
        final double fb = sample(f, b);
        final double whole = simpson(a, b, fa, fm, fb);
        // The first estimate of the integral of |f| tells roughly how large the integral is
        final double size = simpson(a, b, Math.abs(fa), Math.abs(fm), Math.abs(fb));
        final double reachable = Math.max(tolerance, RELATIVE_TOLERANCE * size);
        return adaptive(f, a, b, fa, fm, fb, whole, reachable, maxDepth, 0);
    }

    private static double adaptive(
            final DoubleUnaryOperator f,
            final double a, final double b,
            final double fa, final double fm, final double fb,
            final double whole,
            final double tolerance,
            final int maxDepth,
            final int depth) {
        final double m = midpoint(a, b);
        final double lm = midpoint(a, m);
        final double rm = midpoint(m, b);
        final double flm = sample(f, lm);
        final double frm = sample(f, rm);
        final double left = simpson(a, m, fa, flm, fm);
        final double right = simpson(m, b, fm, frm, fb);
        final double delta = left + right - whole;

        // Interval can no longer be split in floating point: accept what we have.
        final boolean cannotSplit = !(a < lm && lm < m && m < rm && rm < b);

        if (cannotSplit || depth >= maxDepth
                || (depth >= MIN_DEPTH && Math.abs(delta) <= 15 * tolerance)) {
            // Richardson extrapolation improves the estimate by one order.
            return left + right + delta / 15;
        }
        final double halfTolerance = tolerance / 2;
        return adaptive(f, a, m, fa, flm, fm, left, halfTolerance, maxDepth, depth + 1)
                + adaptive(f, m, b, fm, frm, fb, right, halfTolerance, maxDepth, depth + 1);
    }

    private static double simpson(final double a, final double b, final double fa, final double fm, final double fb) {
        return (b - a) / 6 * (fa + 4 * fm + fb);
    }

    /** Midpoint computed without overflow for bounds near Double.MAX_VALUE. */
    private static double midpoint(final double a, final double b) {
        return a / 2 + b / 2;
    }

    private static double sample(final DoubleUnaryOperator f, final double x) {
        final double y = f.applyAsDouble(x);
        if (!Double.isFinite(y)) {
            throw new ArithmeticException("Integrand is not finite at x = " + x + " (value: " + y + ")");
        }
        return y;
    }

    private NumericIntegration() {
    }
}
