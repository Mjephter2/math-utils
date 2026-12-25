package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.internal.Steps;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The jumps of functions of one variable with a step function in them, such as ⌊x⌋ at every whole
 * number: where the graph breaks off at one height and goes on at another.
 *
 * <p>A step function can only jump where the function inside it passes or touches a whole number. Inside
 * a linear function those points are worked out directly, and otherwise they are found numerically, as
 * {@link io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding#rootsIn} finds roots, so
 * the same limits apply. Where a function passes whole numbers without end, as 1/x does next to 0,
 * the jumps too close together to tell apart in the interval are left out. Breaks that do not come from
 * a step function, such as that of |x|/x at 0, are gaps in the domain and are not listed.
 *
 * @since 2.0.0
 */
public final class Jumps {

    /** Heights closer than this are the same height. */
    private static final double SAME_HEIGHT = 1e-7;

    /** The same for large heights, relative to their size. */
    private static final double SAME_LARGE_HEIGHT = 1e-13;

    /** The largest distance from a jump at which the heights beside it are read. */
    private static final double BESIDE = 1e-4;

    /** The same for a jump far from 0, relative to its x, so that rounding x does not matter. */
    private static final double FAR_BESIDE = 1e-8;

    private Jumps() {
    }

    /**
     * One jump. At x = 2, ⌊x⌋ comes from the height 1, has the value 2 and goes on from the height 2.
     *
     * @param x     where it is
     * @param left  the height the graph comes to from the left (the limit from below), infinite where it
     *              grows without bound, as that of ⌊x⌋/x does at 0, or NaN where the function is not
     *              defined there
     * @param value the function's value at x, or NaN where it is not defined
     * @param right the height the graph goes on from (the limit from above), infinite or NaN as for left
     */
    public record Jump(double x, double left, double value, double right) {

        /** {@return whether the graph only goes up here, from the left to the value to the right} */
        boolean goesUp() {
            return isAtMost(this.left, this.value) && isAtMost(this.value, this.right);
        }

        /** {@return whether the graph only goes down here} */
        boolean goesDown() {
            return isAtMost(this.value, this.left) && isAtMost(this.right, this.value);
        }

        private static boolean isAtMost(final double a, final double b) {
            return a <= b || sameHeight(a, b);
        }
    }

    /**
     * {@return the jumps of a function strictly between two points, smallest x first; none for a function
     * without a step function in it} The heights are accurate to about 1e-9, and a height
     * that is the value at x but for that is the value itself.
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, from is not below to, or there are
     * more than {@value Steps#MAX_PLACES} places where the function could jump
     */
    public static List<Jump> in(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        if (!Double.isFinite(from) || !Double.isFinite(to) || !(from < to)) {
            throw new IllegalArgumentException("The interval needs finite bounds with from below to.");
        }
        final List<Double> places = Steps.places(function, from, to);
        final List<Jump> jumps = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            final double x = places.get(i);
            final double before = i == 0 ? from : places.get(i - 1);
            final double after = i == places.size() - 1 ? to : places.get(i + 1);
            final double value = Steps.valueAt(function, x);
            final double left = beside(function, x, before);
            final double right = beside(function, x, after);
            if (!sameHeight(left, value) || !sameHeight(value, right)) {
                jumps.add(new Jump(x, sameHeight(left, value) ? value : left, value,
                        sameHeight(value, right) ? value : right));
            }
        }
        return jumps;
    }

    /**
     * {@return the height the graph comes to at x from the side of a neighbour, up to which it does not jump}
     * It is read from the parabola through three points close to x on that side, and worked out as a limit
     * where the graph is too steep for that, as √(x - ⌊x⌋) is just after every whole number.
     */
    private static double beside(final UnivariateFunction function, final double x, final double neighbour) {
        final double step = Math.copySign(
                Math.min(Math.max(BESIDE, FAR_BESIDE * Math.abs(x)), Math.abs(neighbour - x) / 8), neighbour - x);
        final double height = extrapolated(function, x, step);
        if (Double.isNaN(height) || sameHeight(height, extrapolated(function, x, step / 4))) {
            return Limits.rounded(height);
        }
        try {
            return neighbour < x ? Limits.left(function, x) : Limits.right(function, x);
        } catch (ArithmeticException e) {
            return Double.NaN;
        }
    }

    private static double extrapolated(final UnivariateFunction function, final double x, final double step) {
        return 3 * Steps.valueAt(function, x + step) - 3 * Steps.valueAt(function, x + 2 * step)
                + Steps.valueAt(function, x + 3 * step);
    }

    /** {@return whether two heights are the same number, or both missing} */
    private static boolean sameHeight(final double a, final double b) {
        return Double.compare(a, b) == 0 || Double.isFinite(a) && Math.abs(a - b)
                <= Math.max(SAME_HEIGHT, SAME_LARGE_HEIGHT * Math.abs(a));
    }
}
