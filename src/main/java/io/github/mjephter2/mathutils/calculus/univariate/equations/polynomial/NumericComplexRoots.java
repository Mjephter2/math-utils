package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.core.ComplexNumber;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Works out all the complex roots of a polynomial with doubles, by the Aberth-Ehrlich method: every
 * root is improved at the same time by a Newton step, corrected so that the approximations push
 * each other apart and no two of them settle on the same simple root.
 *
 * <p>A polynomial c is an array with c[k] the coefficient of xᵏ; its first and last coefficients
 * are not 0.
 */
final class NumericComplexRoots {

    /** The most rounds of improvement; a polynomial with simple roots takes about ten. */
    private static final int MAX_ROUNDS = 200;

    /** The rounding error of one operation on doubles, 2^(-52). */
    private static final double EPSILON = Math.ulp(1.0);

    /** The distance, relative to their size, within which roots can be one repeated root. */
    private static final double CLUSTER = 1e-2;

    /** The size of a value, relative to its terms, that counts as 0 at a repeated root. */
    private static final double ZERO_TOLERANCE = 1e-9;

    /** The Newton steps that find a repeated root, each of which about doubles the correct digits. */
    private static final int NEWTON_ROUNDS = 5;

    private NumericComplexRoots() {
    }

    /** A complex number as two doubles, without the checks of {@link ComplexNumber}. */
    record Point(double re, double im) {

        static final Point ZERO = new Point(0, 0);

        Point plus(final Point other) {
            return new Point(this.re + other.re, this.im + other.im);
        }

        Point minus(final Point other) {
            return new Point(this.re - other.re, this.im - other.im);
        }

        Point times(final Point other) {
            return new Point(this.re * other.re - this.im * other.im, this.re * other.im + this.im * other.re);
        }

        Point times(final double factor) {
            return new Point(this.re * factor, this.im * factor);
        }

        double size() {
            return Math.hypot(this.re, this.im);
        }

        /** {@return 1 divided by this number, and 0 for 0, so that equal approximations do not push each other} */
        Point inverse() {
            final double size = size();
            return size == 0 ? ZERO : new Point(this.re / size / size, -this.im / size / size);
        }

        Point conjugate() {
            return new Point(this.re, -this.im);
        }
    }

    /**
     * {@return the roots, as many as the degree, for a polynomial whose roots are all simple} A root
     * a + bi with b not 0 comes with a - bi, whose parts are the same doubles.
     * @param c the coefficients
     */
    static List<Point> simpleRoots(final double[] c) {
        return paired(Arrays.asList(approximate(c)));
    }

    /**
     * {@return the roots, each mapped to its multiplicity} Approximations close together count as one
     * repeated root when the polynomial and enough of its derivatives are 0 there, up to rounding.
     * @param c the coefficients
     */
    static Map<ComplexNumber, Integer> rootsWithMultiplicity(final double[] c) {
        final List<Point> left = new ArrayList<>(Arrays.asList(approximate(c)));
        final List<Point> simple = new ArrayList<>();
        final Map<ComplexNumber, Integer> roots = new HashMap<>();
        while (!left.isEmpty()) {
            final Point first = left.get(0);
            final List<Point> cluster = near(first, left);
            final int multiplicity = cluster.size();
            final Point center = multiplicity == 1 ? first : center(c, cluster);
            if (multiplicity == 1 || !isRepeated(c, center, multiplicity)) {
                simple.add(first);
                left.remove(first);
                continue;
            }
            left.removeAll(cluster);
            roots.put(ComplexNumber.approximate(center.re, center.im), multiplicity);
            if (center.im != 0) {
                left.removeAll(near(center.conjugate(), left));
                roots.put(ComplexNumber.approximate(center.re, -center.im), multiplicity);
            }
        }
        paired(simple).forEach(root -> roots.merge(ComplexNumber.approximate(root.re, root.im), 1, Integer::sum));
        return roots;
    }

    /** {@return the points so close to the given one that they can be the same repeated root} */
    private static List<Point> near(final Point point, final List<Point> points) {
        return points.stream().filter(z -> z.minus(point).size() <= CLUSTER * point.size()).toList();
    }

    /**
     * {@return the root that a cluster of m approximations stands for} A root of p that repeats m
     * times is a simple root of the derivative of order m - 1, where Newton's method finds it
     * precisely, starting from the mean of the cluster.
     */
    private static Point center(final double[] c, final List<Point> cluster) {
        double[] derivative = c;
        for (int k = 1; k < cluster.size(); k++) {
            derivative = derivative(derivative);
        }
        final double[] slope = derivative(derivative);
        Point z = cluster.stream().reduce(Point.ZERO, Point::plus).times(1.0 / cluster.size());
        for (int round = 0; round < NEWTON_ROUNDS; round++) {
            z = z.minus(value(derivative, z).times(value(slope, z).inverse()));
        }
        return rounded(z);
    }

    /** {@return the number with a part that is less than a rounding error of its size set to 0} */
    private static Point rounded(final Point z) {
        final double error = 2 * EPSILON * z.size();
        return new Point(Math.abs(z.re) <= error ? 0 : z.re, Math.abs(z.im) <= error ? 0 : z.im);
    }

    private static Point value(final double[] c, final Point z) {
        Point value = Point.ZERO;
        for (int k = c.length - 1; k >= 0; k--) {
            value = value.times(z).plus(new Point(c[k], 0));
        }
        return value;
    }

    private static double[] derivative(final double[] c) {
        final double[] derivative = new double[c.length - 1];
        for (int k = 0; k < derivative.length; k++) {
            derivative[k] = c[k + 1] * (k + 1);
        }
        return derivative;
    }

    /** {@return whether p, p', p'', .. up to the derivative before the given one are all 0 at z, up to rounding} */
    private static boolean isRepeated(final double[] c, final Point z, final int multiplicity) {
        final Point size = new Point(z.size(), 0);
        double[] derivative = c;
        for (int k = 0; k < multiplicity; k++) {
            final double[] sizes = Arrays.stream(derivative).map(Math::abs).toArray();
            if (value(derivative, z).size() > ZERO_TOLERANCE * value(sizes, size).size()) {
                return false;
            }
            derivative = derivative(derivative);
        }
        return true;
    }

    private static Point[] approximate(final double[] c) {
        final int degree = c.length - 1;
        final double[] reversed = new double[c.length];
        for (int k = 0; k <= degree; k++) {
            reversed[k] = c[degree - k];
        }
        final Point[] z = start(c);
        final boolean[] done = new boolean[degree];
        // Stops at the first round that leaves every approximation as precise as doubles allow
        IntStream.range(0, MAX_ROUNDS).anyMatch(round -> improveAll(c, reversed, z, done));
        return z;
    }

    /** Improves every approximation that is not done yet, and returns whether all of them now are. */
    private static boolean improveAll(final double[] c, final double[] reversed, final Point[] z, final boolean[] done) {
        boolean allDone = true;
        for (int k = 0; k < z.length; k++) {
            if (!done[k]) {
                done[k] = improve(c, reversed, z, k);
                allDone &= done[k];
            }
        }
        return allDone;
    }

    /**
     * Moves the k-th approximation by 1 / (p'(z)/p(z) - Σ 1/(z - zⱼ)).
     * @return whether p(z) was already as close to 0 as rounding lets it be
     */
    private static boolean improve(final double[] c, final double[] reversed, final Point[] z, final int k) {
        // Outside the unit circle p(z) = zⁿ·q(u) with u = 1/z and q the coefficients reversed, whose
        // powers cannot overflow
        final boolean outside = z[k].size() > 1;
        final Point x = outside ? z[k].inverse() : z[k];
        final double[] p = outside ? reversed : c;
        final double size = x.size();
        Point value = Point.ZERO;
        Point derivative = Point.ZERO;
        double scale = 0;
        for (int j = p.length - 1; j >= 0; j--) {
            derivative = derivative.times(x).plus(value);
            value = value.times(x).plus(new Point(p[j], 0));
            scale = scale * size + Math.abs(p[j]);
        }
        if (value.size() == 0) {
            return true;
        }
        Point ratio = derivative.times(value.inverse());
        if (outside) {
            // p'(z)/p(z) = u·(n - u·q'(u)/q(u))
            ratio = x.times(new Point(p.length - 1, 0).minus(x.times(ratio)));
        }
        for (int j = 0; j < z.length; j++) {
            ratio = ratio.minus(z[k].minus(z[j]).inverse());
        }
        z[k] = z[k].minus(ratio.inverse());
        return value.size() <= p.length * EPSILON * scale;
    }

    /**
     * {@return the first approximations, spread over circles whose radii are estimates of the roots'
     * sizes} The estimates are the slopes of the upper hull of the points (k, log|c[k]|).
     */
    private static Point[] start(final double[] c) {
        final Deque<Integer> hull = new ArrayDeque<>();
        for (int k = 0; k < c.length; k++) {
            if (c[k] == 0) {
                continue;
            }
            while (hull.size() > 1) {
                final int last = hull.pop();
                if (slope(c, hull.peek(), last) > slope(c, last, k)) {
                    hull.push(last);
                    break;
                }
            }
            hull.push(k);
        }
        final Point[] z = new Point[c.length - 1];
        int right = hull.pop();
        while (!hull.isEmpty()) {
            final int left = hull.pop();
            final double radius = Math.exp(-slope(c, left, right));
            for (int k = left; k < right; k++) {
                // The shift keeps the points off the real axis and off each other's mirror images
                final double angle = 2 * Math.PI * (k - left) / (right - left) + 0.7 + left;
                z[k] = new Point(radius * Math.cos(angle), radius * Math.sin(angle));
            }
            right = left;
        }
        return z;
    }

    private static double slope(final double[] c, final int from, final int to) {
        return (Math.log(Math.abs(c[to])) - Math.log(Math.abs(c[from]))) / (to - from);
    }

    /**
     * {@return the roots of a polynomial with real coefficients put in conjugate pairs} The root
     * nearest a root's mirror image is its partner; a root that is its own partner is real.
     */
    private static List<Point> paired(final List<Point> points) {
        final List<Point> left = new ArrayList<>(points);
        final List<Point> roots = new ArrayList<>();
        while (!left.isEmpty()) {
            final Point root = left.get(0);
            final Point mirror = root.conjugate();
            Point partner = root;
            for (final Point other : left) {
                if (other.minus(mirror).size() < partner.minus(mirror).size()) {
                    partner = other;
                }
            }
            left.remove(root);
            if (partner == root) {
                roots.add(new Point(root.re, 0));
            } else {
                left.remove(partner);
                final Point mean = rounded(root.plus(partner.conjugate()).times(0.5));
                roots.add(mean);
                roots.add(mean.conjugate());
            }
        }
        return roots;
    }
}
