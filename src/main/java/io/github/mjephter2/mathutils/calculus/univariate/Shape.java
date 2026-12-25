package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericDomains;
import io.github.mjephter2.mathutils.internal.Steps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The shape of a function of one variable in an interval: where it rises and falls, where it
 * bends up and down, and where the bend changes (its inflection points).
 *
 * <p>A function rises where its derivative is positive and falls where it is negative; it bends
 * up (is concave up, like x²) where its second derivative is positive and bends down where it is
 * negative. The derivatives are taken exactly (symbolically) and their roots are found with
 * {@link RootFinding#rootsIn}, so the same limits apply: two changes closer together than one of
 * its steps can be missed. The interval is cut at those roots and at the ends of the pieces of
 * the function's domain, and each part takes the sign of the derivative at its middle. Two parts
 * side by side with the same sign join into one when the point between them is in the domain, so
 * x³ rises across 0 although its derivative is 0 there, but 1/x falls on two separate pieces. Two
 * bends with the same sign also stay apart at a corner or cusp that turns the graph the other way:
 * x^(2/3) bends down on each side of 0, but not across it, as its slope jumps from -∞ up to +∞.
 *
 * <p>A function with a step function in it is cut at its {@link Jumps} too. Two parts that rise join
 * across a jump that goes up, so x + ⌊x⌋ rises all along, but x - ⌊x⌋ starts to rise again at every
 * whole number. A bend never goes on across a jump.
 */
public final class Shape {

    /** Relative difference above which two one-sided slopes count as different. */
    private static final double CORNER_TOLERANCE = 1e-6;

    /**
     * Cuts nearer to each other than this, relative to the interval's length, are one point found in
     * two ways, each with its own rounding.
     */
    private static final double SAME_POINT = 1e-10;

    private Shape() {
    }

    /** Whether a function goes up or down as x grows. */
    public enum Trend {
        /** The function increases: its derivative is positive. */
        RISING,
        /** The function decreases: its derivative is negative. */
        FALLING
    }

    /** Which way a function's graph bends. */
    public enum Bend {
        /** Concave up, like x²: the second derivative is positive. */
        UP,
        /** Concave down, like -x²: the second derivative is negative. */
        DOWN
    }

    /**
     * A stretch of x where a function keeps one trend or one bend.
     *
     * @param from where it starts
     * @param to   where it ends, greater than from
     * @param kind the trend or bend it keeps
     * @param <T>  {@link Trend} or {@link Bend}
     */
    public record Piece<T>(double from, double to, T kind) {
    }

    /**
     * {@return where a function rises and where it falls in [from, to], smallest x first} Parts
     * where the derivative is 0 all along, or cannot be worked out, are left out.
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, from is not below to, or a
     * step function has too many places to jump, as {@link Jumps#in} says
     * Any exception thrown when taking the derivative is passed on unchanged.
     */
    public static List<Piece<Trend>> trendsIn(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        checkInterval(from, to);
        return signPieces(function, function.derivative(), from, to, Trend.RISING, Trend.FALLING, (x, trend) -> true,
                jump -> jump.goesUp() ? Trend.RISING : jump.goesDown() ? Trend.FALLING : null);
    }

    /**
     * {@return where a function bends up and where it bends down in [from, to], smallest x first}
     * Parts where the second derivative is 0 all along (a straight line), or cannot be worked out,
     * are left out.
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, from is not below to, or a
     * step function has too many places to jump, as {@link Jumps#in} says
     * Any exception thrown when taking the derivatives is passed on unchanged.
     */
    public static List<Piece<Bend>> bendsIn(final UnivariateFunction function, final double from, final double to) {
        Objects.requireNonNull(function, "function");
        checkInterval(from, to);
        final UnivariateFunction slope = function.derivative();
        final RealSet slopeDomain = NumericDomains.within(slope, Range.closed(from, to));
        return signPieces(function, slope.derivative(), from, to, Bend.UP, Bend.DOWN,
                (x, bend) -> bendsAcross(slope, slopeDomain, x, bend), jump -> null);
    }

    /**
     * {@return the inflection points of a function in [from, to], smallest first: the x values
     * where its graph changes from bending up to bending down or back, that are in its domain and
     * where the graph has a tangent line}
     * For x³ that is 0; x⁴ has none, as it bends up on both sides of 0. A corner, where the slopes
     * from the left and from the right are different numbers, has no tangent line, so |x² − 4| has no
     * inflection points at ±2; x^(1/3) has one at 0, where its tangent is vertical.
     * @param function the function
     * @param from the start of the interval
     * @param to the end of the interval, greater than from
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when a bound is not finite, from is not below to, or a
     * step function has too many places to jump, as {@link Jumps#in} says
     * Any exception thrown when taking the derivatives is passed on unchanged.
     */
    public static List<Double> inflectionsIn(final UnivariateFunction function, final double from, final double to) {
        final List<Piece<Bend>> bends = bendsIn(function, from, to);
        final RealSet domain = NumericDomains.within(function, Range.closed(from, to));
        final UnivariateFunction slope = function.derivative();
        final RealSet slopeDomain = NumericDomains.within(slope, Range.closed(from, to));
        final Set<Double> jumps = Jumps.in(function, from, to).stream().map(Jumps.Jump::x).collect(Collectors.toSet());
        final List<Double> points = new ArrayList<>();
        for (int i = 1; i < bends.size(); i++) {
            final double x = bends.get(i).from();
            if (jumps.contains(x)) {
                continue;
            }
            if (bends.get(i - 1).to() == x && bends.get(i - 1).kind() != bends.get(i).kind()
                    && domain.contains(x) && (slopeDomain.contains(x) || !isCorner(slope, x))) {
                points.add(x);
            }
        }
        return points;
    }

    /**
     * {@return the parts of [from, to] where g is positive (labelled {@code positive}) or negative
     * (labelled {@code negative}), cut at g's roots and at the ends of f's and g's domain pieces, and
     * keeping only parts inside f's domain; two parts side by side with the same label join into one
     * where the point between them is in f's domain and {@code joins} says so}
     */
    private static <T> List<Piece<T>> signPieces(final UnivariateFunction function, final UnivariateFunction g,
                                                 final double from, final double to,
                                                 final T positive, final T negative,
                                                 final BiPredicate<Double, T> joins,
                                                 final Function<Jumps.Jump, T> kindOfJump) {
        final RealSet domain = NumericDomains.within(function, Range.closed(from, to));
        final Map<Double, Optional<T>> jumps = new HashMap<>();
        Jumps.in(function, from, to).forEach(jump -> jumps.put(jump.x(), Optional.ofNullable(kindOfJump.apply(jump))));
        final TreeSet<Double> cuts = new TreeSet<>(List.of(from, to));
        cuts.addAll(jumps.keySet());
        addEnds(cuts, domain);
        // the slope or the bend can change where f' or f'' is not defined, as the slope of x^(2/3)
        // does at 0, so the gaps in g's domain cut too
        addEnds(cuts, NumericDomains.within(g, Range.closed(from, to)));
        // and where g jumps, as the slope of |x - ⌊x⌋ - 1/2| does at every whole number
        Steps.places(g, from, to).forEach(place -> addCut(cuts, place));
        RootFinding.rootsIn(g, from, to).forEach(root -> addCut(cuts, root));
        final BiPredicate<Double, T> joinsAcross = (x, kind) -> jumps.containsKey(x)
                ? jumps.get(x).filter(kind::equals).isPresent() : joins.test(x, kind);
        final List<Piece<T>> pieces = new ArrayList<>();
        Double start = null;
        for (final double end : cuts) {
            if (start != null) {
                addPiece(pieces, domain, g, start, end, positive, negative, joinsAcross);
            }
            start = end;
        }
        return pieces;
    }

    private static void addEnds(final TreeSet<Double> cuts, final RealSet set) {
        for (final Range interval : set.getIntervals()) {
            addCut(cuts, interval.getLowerBound());
            addCut(cuts, interval.getUpperBound());
        }
    }

    /** Adds a cut strictly between the first and the last, unless it is the same point as one already there. */
    private static void addCut(final TreeSet<Double> cuts, final double x) {
        final double same = SAME_POINT * (cuts.last() - cuts.first());
        if (x > cuts.first() && x < cuts.last() && x - cuts.floor(x) > same && cuts.ceiling(x) - x > same) {
            cuts.add(x);
        }
    }

    private static <T> void addPiece(final List<Piece<T>> pieces, final RealSet domain, final UnivariateFunction g,
                                     final double start, final double end, final T positive, final T negative,
                                     final BiPredicate<Double, T> joins) {
        final double middle = start + (end - start) / 2;
        if (!domain.contains(middle)) {
            return;
        }
        final double sign = Math.signum(valueAt(g, middle));
        if (sign == 0 || Double.isNaN(sign)) {
            return;
        }
        final T kind = sign > 0 ? positive : negative;
        if (!pieces.isEmpty()) {
            final Piece<T> last = pieces.get(pieces.size() - 1);
            if (last.kind() == kind && last.to() == start && domain.contains(start)
                    && joins.test(start, kind)) {
                pieces.set(pieces.size() - 1, new Piece<>(last.from(), end, kind));
                return;
            }
        }
        pieces.add(new Piece<>(start, end, kind));
    }

    /** {@return f(x), or NaN where f cannot be worked out there} */
    private static double valueAt(final UnivariateFunction function, final double x) {
        try {
            return function.evaluate(x);
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }

    /** The slopes of a graph just left and just right of a point, each a number, -∞ or +∞. */
    private record Slopes(double left, double right) {

        /** {@return whether they are the same number, or the same infinity} */
        private boolean areEqual() {
            return this.left == this.right || Math.abs(this.left - this.right)
                    < CORNER_TOLERANCE * Math.max(1, Math.min(Math.abs(this.left), Math.abs(this.right)));
        }
    }

    /** {@return the slopes on both sides of x, or nothing when one of them has no limit there} */
    private static Optional<Slopes> slopesAt(final UnivariateFunction slope, final double x) {
        try {
            return Optional.of(new Slopes(Limits.left(slope, x), Limits.right(slope, x)));
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
    }

    /** {@return whether the slopes from the left and from the right of x are different numbers} */
    private static boolean isCorner(final UnivariateFunction slope, final double x) {
        return slopesAt(slope, x).filter(slopes -> Double.isFinite(slopes.left()) && Double.isFinite(slopes.right())
                && !slopes.areEqual()).isPresent();
    }

    /**
     * {@return whether a graph that bends one way on both sides of x bends that way across x too: where
     * the slope is the same on both sides, or goes up at a corner between two parts that bend up, as
     * for |x| + x², or down between two that bend down}
     */
    private static boolean bendsAcross(final UnivariateFunction slope, final RealSet slopeDomain, final double x,
                                       final Bend bend) {
        return slopesAt(slope, x)
                .map(slopes -> slopes.areEqual() || (slopes.left() < slopes.right()) == (bend == Bend.UP))
                .orElseGet(() -> slopeDomain.contains(x));
    }

    private static void checkInterval(final double from, final double to) {
        if (!Double.isFinite(from) || !Double.isFinite(to) || !(from < to)) {
            throw new IllegalArgumentException("The interval needs finite bounds with from below to.");
        }
    }
}
