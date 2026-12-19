package io.github.mjephter2.mathutils.calculus.univariate.roots;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;

import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

/**
 * Numeric roots of functions of one variable: an x where f(x) = 0.
 * <ul>
 *   <li>{@link #bisection} halves an interval [a, b] where f changes sign until it is small
 *   enough. It always works for a continuous function, but needs about 40 steps for 12 digits.</li>
 *   <li>{@link #newton} starts from a guess and follows the tangent line, using the function's
 *   exact derivative. It is fast near a simple root, but can fail from a poor guess.</li>
 *   <li>{@link #brent} combines bisection with interpolation: as safe as bisection, usually as
 *   fast as Newton's method, and needs no derivative. {@link #findRoot} uses it.</li>
 * </ul>
 * A root is found to within the given tolerance (absolute, in x), or {@link #DEFAULT_TOLERANCE}.
 * When the function is NaN (not a number) or infinite at a point the method needs, an
 * {@link ArithmeticException} is thrown, since the root cannot be trusted.
 */
public final class RootFinding {

    /** The tolerance in x used when none is given. */
    public static final double DEFAULT_TOLERANCE = 1e-12;

    /** The most steps Newton's method takes before giving up. */
    public static final int NEWTON_MAX_ITERATIONS = 100;

    private static final double EPSILON = Math.ulp(1.0);

    private RootFinding() {
    }

    /**
     * {@return a root in [a, b], where f changes sign, found by Brent's method to the default tolerance}
     * @param function the function to find a root of
     * @param a one end of the interval
     * @param b the other end of the interval
     * @see #brent(UnivariateFunction, double, double, double)
     */
    public static double findRoot(final UnivariateFunction function, final double a, final double b) {
        return brent(function, a, b, DEFAULT_TOLERANCE);
    }

    /**
     * {@return a root in [a, b] by bisection, to the default tolerance}
     * @param function the function to find a root of
     * @param a one end of the interval
     * @param b the other end of the interval
     * @see #bisection(UnivariateFunction, double, double, double)
     */
    public static double bisection(final UnivariateFunction function, final double a, final double b) {
        return bisection(function, a, b, DEFAULT_TOLERANCE);
    }

    /**
     * {@return a root in [a, b] by bisection: the interval is halved, keeping the half where f changes
     * sign, until it is no wider than twice the tolerance (or cannot be split further), and its
     * midpoint is returned} A bound where f is 0 is returned as it is. The bounds may be given
     * in either order.
     * @param function the function to find a root of
     * @param a one end of the interval
     * @param b the other end of the interval
     * @param tolerance the absolute tolerance on the root, greater than 0
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, the tolerance is not a finite
     * number above 0, or f has the same sign at both bounds
     * @throws ArithmeticException when f is not finite at a point it is evaluated at
     */
    public static double bisection(final UnivariateFunction function, final double a, final double b, final double tolerance) {
        final DoubleUnaryOperator f = operator(function);
        checkTolerance(tolerance);
        double low = Math.min(a, b);
        double high = Math.max(a, b);
        double fLow = value(f, checkBound(low));
        final double fHigh = value(f, checkBound(high));
        if (fLow == 0) {
            return low;
        }
        if (fHigh == 0) {
            return high;
        }
        checkSignChange(fLow, fHigh, low, high);
        while (true) {
            final double middle = low / 2 + high / 2;
            if ((high - low) / 2 <= tolerance || middle <= low || middle >= high) {
                return middle;
            }
            final double fMiddle = value(f, middle);
            if (fMiddle == 0) {
                return middle;
            }
            if ((fMiddle < 0) == (fLow < 0)) {
                low = middle;
                fLow = fMiddle;
            } else {
                high = middle;
            }
        }
    }

    /**
     * {@return a root near the guess by Newton's method, to the default tolerance}
     * @param function the function to find a root of
     * @param guess the starting point
     * @see #newton(UnivariateFunction, double, double)
     */
    public static double newton(final UnivariateFunction function, final double guess) {
        return newton(function, guess, DEFAULT_TOLERANCE);
    }

    /**
     * {@return a root near the guess by Newton's method: x is replaced by x - f(x) / f'(x), with the
     * function's exact derivative, until a step is no larger than the tolerance (plus a few
     * units of rounding for large x) or f(x) is 0} Which root is found depends on the guess.
     * @param function the function to find a root of
     * @param guess the starting point
     * @param tolerance the absolute tolerance on the root, greater than 0
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when the guess is not finite or the tolerance is not a
     * finite number above 0
     * @throws ArithmeticException when the derivative is 0 at a step, f or its derivative is not
     * finite at a step, or no root is reached within {@link #NEWTON_MAX_ITERATIONS} steps
     */
    public static double newton(final UnivariateFunction function, final double guess, final double tolerance) {
        final DoubleUnaryOperator f = operator(function);
        final DoubleUnaryOperator derivative = operator(function.derivative());
        checkTolerance(tolerance);
        double x = checkBound(guess);
        for (int i = 0; i < NEWTON_MAX_ITERATIONS; i++) {
            final double fx = value(f, x);
            if (fx == 0) {
                return x;
            }
            final double slope = value(derivative, x);
            if (slope == 0) {
                throw new ArithmeticException("Newton's method stopped: the derivative is 0 at x = " + x);
            }
            final double step = fx / slope;
            x -= step;
            if (!Double.isFinite(x)) {
                throw new ArithmeticException("Newton's method diverged");
            }
            if (Math.abs(step) <= tolerance + 4 * EPSILON * Math.abs(x)) {
                return x;
            }
        }
        throw new ArithmeticException("Newton's method found no root within " + NEWTON_MAX_ITERATIONS
                + " steps from x = " + guess);
    }

    /**
     * {@return a root in [a, b] by Brent's method, to the default tolerance}
     * @param function the function to find a root of
     * @param a one end of the interval
     * @param b the other end of the interval
     * @see #brent(UnivariateFunction, double, double, double)
     */
    public static double brent(final UnivariateFunction function, final double a, final double b) {
        return brent(function, a, b, DEFAULT_TOLERANCE);
    }

    /**
     * {@return a root in [a, b], where f changes sign, by Brent's method: each step tries inverse
     * quadratic interpolation or the secant line, and falls back to bisection when those would
     * not shrink the interval fast enough, so it never does worse than bisection by much} A
     * bound where f is 0 is returned as it is. The bounds may be given in either order.
     * @param function the function to find a root of
     * @param a one end of the interval
     * @param b the other end of the interval
     * @param tolerance the absolute tolerance on the root, greater than 0
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, the tolerance is not a finite
     * number above 0, or f has the same sign at both bounds
     * @throws ArithmeticException when f is not finite at a point it is evaluated at
     */
    public static double brent(final UnivariateFunction function, final double a, final double b, final double tolerance) {
        final DoubleUnaryOperator f = operator(function);
        checkTolerance(tolerance);
        double previous = checkBound(a);
        double best = checkBound(b);
        double fPrevious = value(f, previous);
        double fBest = value(f, best);
        if (fPrevious == 0) {
            return previous;
        }
        if (fBest == 0) {
            return best;
        }
        checkSignChange(fPrevious, fBest, a, b);
        // best is the best estimate, other is where f has the other sign, previous is the last best
        double other = previous;
        double fOther = fPrevious;
        double step = best - previous;
        double lastStep = step;
        // each step shrinks the interval at least as fast as bisection every few steps, so this ends
        while (true) {
            if ((fBest > 0) == (fOther > 0)) {
                other = previous;
                fOther = fPrevious;
                step = best - previous;
                lastStep = step;
            }
            if (Math.abs(fOther) < Math.abs(fBest)) {
                previous = best;
                best = other;
                other = previous;
                fPrevious = fBest;
                fBest = fOther;
                fOther = fPrevious;
            }
            final double tol = 2 * EPSILON * Math.abs(best) + tolerance / 2;
            final double half = (other - best) / 2;
            if (Math.abs(half) <= tol || fBest == 0) {
                return best;
            }
            if (Math.abs(lastStep) >= tol && Math.abs(fPrevious) > Math.abs(fBest)) {
                final double s = fBest / fPrevious;
                double p;
                double q;
                if (previous == other) {
                    // secant step
                    p = 2 * half * s;
                    q = 1 - s;
                } else {
                    // inverse quadratic interpolation
                    final double qq = fPrevious / fOther;
                    final double r = fBest / fOther;
                    p = s * (2 * half * qq * (qq - r) - (best - previous) * (r - 1));
                    q = (qq - 1) * (r - 1) * (s - 1);
                }
                if (p > 0) {
                    q = -q;
                }
                p = Math.abs(p);
                final double limit = Math.min(3 * half * q - Math.abs(tol * q), Math.abs(lastStep * q));
                if (2 * p < limit) {
                    lastStep = step;
                    step = p / q;
                } else {
                    step = half;
                    lastStep = step;
                }
            } else {
                step = half;
                lastStep = step;
            }
            previous = best;
            fPrevious = fBest;
            best += Math.abs(step) > tol ? step : Math.copySign(tol, half);
            fBest = value(f, best);
        }
    }

    private static DoubleUnaryOperator operator(final UnivariateFunction function) {
        Objects.requireNonNull(function, "function");
        return function::evaluate;
    }

    private static double value(final DoubleUnaryOperator f, final double x) {
        final double y = f.applyAsDouble(x);
        if (!Double.isFinite(y)) {
            throw new ArithmeticException("The function is not finite at x = " + x + " (value: " + y + ")");
        }
        return y;
    }

    private static double checkBound(final double x) {
        if (!Double.isFinite(x)) {
            throw new IllegalArgumentException("Points must be finite, got " + x);
        }
        return x;
    }

    private static void checkTolerance(final double tolerance) {
        if (!Double.isFinite(tolerance) || tolerance <= 0) {
            throw new IllegalArgumentException("Tolerance must be a finite positive number, got " + tolerance);
        }
    }

    private static void checkSignChange(final double fa, final double fb, final double a, final double b) {
        if ((fa > 0) == (fb > 0)) {
            throw new IllegalArgumentException("The function has the same sign at " + a + " and " + b
                    + ", so a root between them is not guaranteed");
        }
    }
}
