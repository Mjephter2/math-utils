package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.TreeSet;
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

    /** The most places {@link #places} lists. */
    public static final int MAX_PLACES = 2_000;

    /** A function that passes this many whole numbers in one scanned step is next to an asymptote. */
    private static final int MAX_PER_STEP = 50;

    /** How near a whole number, relative to its size, a function must come to count as reaching it. */
    private static final double TOUCHES = 1e-9;

    /** A place below ROUND found numerically is taken to be a multiple of 1/ROUND when it is one but for rounding. */
    private static final double ROUND = 1e6;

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
     * {@return the x strictly between two points where a step function in the function can jump, smallest
     * first: where the function inside it passes or touches a whole number, or can jump itself}
     * @param function the function
     * @param from the start of the interval, finite
     * @param to the end of the interval, finite and greater than from
     * @throws IllegalArgumentException when there are more than {@value #MAX_PLACES}
     */
    public static List<Double> places(final UnivariateFunction function, final double from, final double to) {
        final TreeSet<Double> found = new TreeSet<>();
        addPlaces(function, from, to, found);
        // one place found in two ways, each with its own rounding, counts once
        final double same = 1e-13 * Math.max(Math.abs(from), Math.abs(to));
        final List<Double> places = new ArrayList<>();
        for (final double place : found) {
            final double round = Math.rint(place * ROUND) / ROUND + 0.0;
            final double x = Math.abs(place) < ROUND && Math.abs(round - place) <= same ? round : place;
            if (x > from && x < to && (places.isEmpty() || x - places.get(places.size() - 1) > same)) {
                places.add(x);
            }
        }
        return places;
    }

    private static void addPlaces(final UnivariateFunction function, final double from, final double to,
                                  final TreeSet<Double> places) {
        for (final UnivariateFunction part : NumericDomains.partsOf(function)) {
            addPlaces(part, from, to, places);
        }
        if (function instanceof StepFunction step) {
            final UnivariateFunction inner = step.getInnerFunction();
            final OptionalDouble slope = PolynomialFunction.linearSlope(inner);
            if (slope.isEmpty()) {
                scan(inner, from, to, places);
            } else if (slope.getAsDouble() != 0) {
                solve(inner, slope.getAsDouble(), from, to, places);
            }
        }
        if (places.size() > MAX_PLACES) {
            throw new IllegalArgumentException("The function has more than " + MAX_PLACES + " steps in the interval");
        }
    }

    /** Adds the x where a linear function is a whole number, no more of them than it takes to be over the limit. */
    private static void solve(final UnivariateFunction inner, final double slope, final double from, final double to,
                              final TreeSet<Double> places) {
        final double start = inner.evaluate(0);
        final double low = Math.ceil(Math.min(inner.evaluate(from), inner.evaluate(to)));
        final double count = Math.min(MAX_PLACES, Math.floor(Math.max(inner.evaluate(from), inner.evaluate(to))) - low);
        for (int i = 0; i <= count; i++) {
            places.add((low + i - start) / slope + 0.0);
        }
    }

    /** Adds the x where any other function passes a whole number between two scanned points, or touches one. */
    private static void scan(final UnivariateFunction inner, final double from, final double to,
                             final TreeSet<Double> places) {
        final List<Double> jumps = places(inner, from, to);
        final TreeSet<Double> points = new TreeSet<>(jumps);
        for (int i = 0; i <= RootFinding.SCAN_STEPS; i++) {
            points.add(from + (to - from) * i / RootFinding.SCAN_STEPS);
        }
        double start = from;
        for (final double end : points.tailSet(from, false)) {
            // where the inner function jumps itself, look just beside the jump
            final double inset = (end - start) * 1e-6;
            addPassed(inner, jumps.contains(start) ? start + inset : start, jumps.contains(end) ? end - inset : end,
                    places);
            start = end;
        }
        for (final double x : RootFinding.rootsIn(inner.derivative(), from, to)) {
            if (isNear(valueAt(inner, x), Math.rint(valueAt(inner, x)))) {
                places.add(x);
            }
        }
    }

    /** Adds the x in [start, end] where the function is a whole number between its values at the two ends. */
    private static void addPassed(final UnivariateFunction inner, final double start, final double end,
                                  final TreeSet<Double> places) {
        final double first = valueAt(inner, start);
        final double last = valueAt(inner, end);
        final double low = Math.ceil(Math.min(first, last));
        final double high = Math.floor(Math.max(first, last));
        if (first == last || Double.isNaN(high - low) || high - low >= MAX_PER_STEP) {
            return;
        }
        for (double whole = low; whole <= high; whole++) {
            final double x = passes(inner, whole, start, end, last > first);
            // not near the whole number where a gap in the domain was crossed instead
            if (isNear(valueAt(inner, x), whole)) {
                places.add(x);
            }
        }
    }

    /** {@return the double in [start, end] at which the function is nearest the height it passes, by halving} */
    private static double passes(final UnivariateFunction inner, final double height, final double start,
                                 final double end, final boolean rises) {
        double low = start;
        double high = end;
        for (double middle = low / 2 + high / 2; low < middle && middle < high; middle = low / 2 + high / 2) {
            if (valueAt(inner, middle) < height == rises) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return Math.abs(valueAt(inner, low) - height) < Math.abs(valueAt(inner, high) - height) ? low : high;
    }

    private static boolean isNear(final double value, final double whole) {
        return Math.abs(value - whole) <= TOUCHES * Math.max(1, Math.abs(whole));
    }

    /**
     * {@return f(x), or NaN where f is not defined, not finite or cannot be worked out}
     * @param function the function f
     * @param x the value of the variable
     */
    public static double valueAt(final UnivariateFunction function, final double x) {
        try {
            final double value = function.evaluate(x);
            return Double.isFinite(value) ? value : Double.NaN;
        } catch (RuntimeException e) {
            return Double.NaN;
        }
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
