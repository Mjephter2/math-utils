package io.github.mjephter2.mathutils.calculus.univariate.roots;

import io.github.mjephter2.mathutils.calculus.univariate.Jumps;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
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
 *   <li>{@link #rootsIn} looks for every root in an interval, for example to mark them on a graph.</li>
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

    /** How many equal steps {@link #rootsIn} splits its interval into when it looks for sign changes. */
    public static final int SCAN_STEPS = 2_000;

    /**
     * How close to 0, relative to the values at the ends of its step, f must be at a root that
     * {@link #rootsIn} found by a sign change; further away, the sign change was a jump such as
     * tan x at π/2, not a root.
     */
    static final double ROOT_CHECK = 1e-8;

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
     * {@return the roots of a function in [from, to], smallest first} The interval is split into
     * {@value #SCAN_STEPS} equal steps and f is worked out at each end of each step (only where
     * it is defined). A root is reported
     * <ul>
     *   <li>where f is exactly 0 at a step's end, unless f is also 0 at the step ends beside it
     *   (then f is 0 on a whole stretch, which has no single root to report), and</li>
     *   <li>where f changes sign across a step that lies in one piece of f's domain: the root is
     *   found by {@link #brent} and kept when f there is close to 0, which leaves out a jump
     *   across an asymptote, as tan x makes at π/2.</li>
     * </ul>
     * and, for a function with a step function in it, where f is 0 at a jump.
     * A root where f touches 0 without changing sign, such as 0 for x², is found only when it
     * falls exactly on a step's end, and two roots closer together than one step can be missed.
     * When f cannot work out its domain (as for some quotients whose denominator is not a
     * polynomial), every x is tried, and a jump across a gap is still left out by the check above.
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, from is not below to, or a
     * step function has too many places to jump, as {@link Jumps#in} says
     */
    public static List<Double> rootsIn(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        checkBound(from);
        checkBound(to);
        if (!(from < to)) {
            throw new IllegalArgumentException("The interval must have from < to, got [" + from + ", " + to + "]");
        }
        final RealSet domain = domainOf(function);
        final double[] xs = new double[SCAN_STEPS + 1];
        final double[] ys = new double[SCAN_STEPS + 1];
        for (int i = 0; i <= SCAN_STEPS; i++) {
            xs[i] = i == SCAN_STEPS ? to : from + (to - from) * i / SCAN_STEPS;
            ys[i] = definedValue(function, domain, xs[i]);
        }
        final List<Double> roots = new ArrayList<>();
        for (int i = 0; i <= SCAN_STEPS; i++) {
            if (ys[i] == 0 && (i == 0 || ys[i - 1] != 0) && (i == SCAN_STEPS || ys[i + 1] != 0)) {
                roots.add(xs[i]);
            }
            if (i > 0 && changesSign(ys[i - 1], ys[i]) && inOnePiece(domain, xs[i - 1], xs[i])) {
                signChangeRoot(function, xs[i - 1], ys[i - 1], xs[i], ys[i]).ifPresent(roots::add);
            }
        }
        addRootsAtJumps(function, from, to, roots);
        return roots;
    }

    /**
     * Adds the jumps where the function is 0, such as every whole number for x - ⌊x⌋, which comes to them from
     * the height 1, unless it stays 0 next to the jump, as ⌊x⌋ does from 0 on. In that case there is no
     * single root, and one found on a step's end is taken out.
     */
    private static void addRootsAtJumps(final UnivariateFunction function, final double from, final double to,
                                        final List<Double> roots) {
        for (final Jumps.Jump jump : Jumps.in(function, from, to)) {
            if (jump.value() == 0) {
                roots.removeIf(root -> Math.abs(root - jump.x()) <= DEFAULT_TOLERANCE * Math.max(1, Math.abs(root)));
                final double beside = (to - from) / SCAN_STEPS / 10;
                if (!staysZero(function, jump.left(), jump.x() - beside)
                        && !staysZero(function, jump.right(), jump.x() + beside)) {
                    roots.add(jump.x());
                }
            }
        }
        roots.sort(null);
    }

    /** {@return whether a function that comes to a height next to a jump is 0 there and at a point nearby} */
    private static boolean staysZero(final UnivariateFunction function, final double height, final double nearby) {
        return height == 0 && function.evaluate(nearby) == 0;
    }

    /** {@return the function's domain, or every real number when the function cannot work it out} */
    private static RealSet domainOf(final UnivariateFunction function) {
        try {
            return function.getDomain();
        } catch (UnsupportedOperationException e) {
            return RealSet.all();
        }
    }

    /** {@return f(x) where x is in the domain and f(x) is a finite number, NaN otherwise} */
    private static double definedValue(final UnivariateFunction function, final RealSet domain, final double x) {
        if (!domain.contains(x)) {
            return Double.NaN;
        }
        try {
            final double y = function.evaluate(x);
            return Double.isFinite(y) ? y : Double.NaN;
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }

    /** {@return whether one value is below 0 and the other above it (false when either is NaN or 0)} */
    private static boolean changesSign(final double a, final double b) {
        return (a < 0 && b > 0) || (a > 0 && b < 0);
    }

    /** {@return whether a and b lie in the same interval of the domain, so f has no gap between them} */
    private static boolean inOnePiece(final RealSet domain, final double a, final double b) {
        return domain.getIntervals().stream().anyMatch(interval -> interval.includes(a) && interval.includes(b));
    }

    /**
     * {@return the root between a and b, where f changes sign, or nothing when f does not come
     * close to 0 there (a jump, not a root)}
     */
    private static Optional<Double> signChangeRoot(final UnivariateFunction function, final double a,
            final double fa, final double b, final double fb) {
        final double root;
        final double value;
        try {
            root = brent(function, a, b);
            value = function.evaluate(root);
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
        final double scale = Math.max(1, Math.max(Math.abs(fa), Math.abs(fb)));
        return Math.abs(value) <= ROOT_CHECK * scale ? Optional.of(root) : Optional.empty();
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
