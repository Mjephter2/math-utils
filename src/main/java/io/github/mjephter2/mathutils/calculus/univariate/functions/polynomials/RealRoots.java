package io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Finds the real roots of a polynomial numerically. Between two neighbouring roots of p' the
 * polynomial is monotonic, so it has at most one root there, found by bisection. Near a root of a
 * polynomial of high degree the terms are far larger than their sum, and rounding errors can hide
 * its sign, so a value too close to 0 is worked out again with twice the digits (about 32).
 */
final class RealRoots {

    /** The rounding error of one operation on doubles, 2^(-52). */
    private static final double EPSILON = Math.ulp(1.0);

    /** The largest size up to which every whole number is a double, 2^53. */
    private static final double LARGEST_WHOLE = 0x1p53;

    /** Splits a double into two halves of 26 digits, whose products are exact. */
    private static final double SPLITTER = 0x1p27 + 1;

    private RealRoots() {
    }

    /**
     * A polynomial whose coefficients are each the sum of two doubles, a value and what rounding it
     * left out, indexed by exponent.
     * @param high the coefficients as doubles
     * @param low what is left of each
     */
    private record Coefficients(double[] high, double[] low) {

        int degree() {
            return this.high.length - 1;
        }

        /** {@return the derivative, times a power of 2 that brings its largest coefficient near 1} */
        Coefficients scaledDerivative() {
            final double[] slope = new double[degree()];
            final double[] slopeLow = new double[degree()];
            int exponent = Integer.MIN_VALUE;
            for (int i = 1; i <= degree(); i++) {
                slope[i - 1] = i * this.high[i];
                slopeLow[i - 1] = productError(i, this.high[i], slope[i - 1]) + i * this.low[i];
                exponent = Math.max(exponent, Math.getExponent(slope[i - 1]));
            }
            for (int i = 0; i < slope.length; i++) {
                slope[i] = Math.scalb(slope[i], -exponent);
                slopeLow[i] = Math.scalb(slopeLow[i], -exponent);
            }
            return new Coefficients(slope, slopeLow);
        }

        /** {@return the sum of the sizes of the terms at x} */
        double scale(final double x) {
            final double size = Math.abs(x);
            double scale = 0;
            for (int i = degree(); i >= 0; i--) {
                scale = scale * size + Math.abs(this.high[i]);
            }
            return scale;
        }

        /** {@return the value at x, worked out with twice the digits of a double when a double cannot tell its sign} */
        double value(final double x) {
            final double value = evaluate(this.high, x);
            if (Math.abs(value) > 4 * (degree() + 1) * EPSILON * scale(x)) {
                return value;
            }
            final double precise = preciseValue(x);
            // splitting a number above 1e300 overflows
            return Double.isNaN(precise) ? value : precise;
        }

        /** {@return the value at x by Horner's rule on sums of two doubles} */
        private double preciseValue(final double x) {
            double sum = 0;
            double rest = 0;
            for (int i = degree(); i >= 0; i--) {
                final double product = sum * x;
                final double productRest = productError(sum, x, product) + rest * x;
                final double total = product + this.high[i];
                final double back = total - product;
                final double totalRest = (product - (total - back)) + (this.high[i] - back) + productRest + this.low[i];
                sum = total + totalRest;
                rest = totalRest - (sum - total);
            }
            return sum;
        }
    }

    /** {@return a·b minus its rounded value, exactly} */
    private static double productError(final double a, final double b, final double product) {
        final double aBig = SPLITTER * a;
        final double aHigh = aBig - (aBig - a);
        final double aLow = a - aHigh;
        final double bBig = SPLITTER * b;
        final double bHigh = bBig - (bBig - b);
        final double bLow = b - bHigh;
        return aLow * bLow - (product - aHigh * bHigh - aLow * bHigh - aHigh * bLow);
    }

    static double evaluate(final double[] c, final double x) {
        double value = 0;
        for (int i = c.length - 1; i >= 0; i--) {
            value = value * x + c[i];
        }
        return value;
    }

    /**
     * {@return the distinct real roots, in increasing order, of the polynomial with coefficients c,
     * indexed by exponent, with a nonzero leading coefficient} The roots
     * of each derivative bound the monotonic pieces of the one before it, so the derivatives are
     * solved from the quadratic one up, in a loop rather than by recursion, which would overflow
     * the stack for a polynomial of high degree. A polynomial with no constant term is xᵐ·q(x): 0
     * is a root, exactly, and the others are the roots of q.
     */
    static List<Double> of(final double[] c) {
        if (c[0] == 0) {
            int lowest = 0;
            while (c[lowest] == 0) {
                lowest++;
            }
            final List<Double> roots = new ArrayList<>(of(Arrays.copyOfRange(c, lowest, c.length)));
            roots.add(0.0);
            roots.sort(Double::compare);
            return roots;
        }
        final int degree = c.length - 1;
        final boolean exact = Arrays.stream(c).allMatch(a -> a == Math.rint(a) && Math.abs(a) <= LARGEST_WHOLE);
        if (degree <= 2) {
            return lowDegreeRoots(c, exact);
        }
        // derivatives[k] is the k-th derivative, of degree degree - k
        final Coefficients[] derivatives = new Coefficients[degree - 1];
        derivatives[0] = new Coefficients(c, new double[c.length]);
        for (int k = 1; k < degree - 1; k++) {
            derivatives[k] = derivatives[k - 1].scaledDerivative();
        }
        final double tolerance = tolerance(degree, exact);
        List<Double> roots = lowDegreeRoots(derivatives[degree - 2].high, exact);
        for (int k = degree - 3; k >= 0; k--) {
            roots = rootsBetween(derivatives[k], roots, tolerance);
        }
        return roots;
    }

    /**
     * {@return the size of a value, relative to its terms, that counts as 0 at a repeated root} Whole
     * coefficients are exact, so only the rounding of the root itself is allowed for, which moves
     * the value at a repeated root by its square. Any other coefficient can be a rounded one, as
     * those of (x - 1/3)² are, which can split a repeated root or lift it off the axis.
     */
    private static double tolerance(final int degree, final boolean exact) {
        return exact ? 64.0 * (degree + 1) * (degree + 1) * EPSILON * EPSILON : 64 * (degree + 1) * EPSILON;
    }

    /**
     * {@return the roots of a polynomial of degree 0, 1 or 2, by the exact formulas}
     * @param c the coefficients
     * @param exact whether the coefficients are exact; if not, a discriminant within rounding of 0 is 0
     */
    private static List<Double> lowDegreeRoots(final double[] c, final boolean exact) {
        final int degree = c.length - 1;
        final List<Double> roots = new ArrayList<>();
        if (degree == 1) {
            roots.add(-c[0] / c[1] + 0.0);
        } else if (degree == 2) {
            final double discriminant = c[1] * c[1] - 4 * c[2] * c[0];
            if (Math.abs(discriminant) <= (exact ? 0 : 8 * EPSILON * c[1] * c[1])) {
                roots.add(-c[1] / (2 * c[2]) + 0.0);
            } else if (discriminant > 0) {
                // The stable form, which avoids subtracting two close numbers
                final double q = -0.5 * (c[1] + Math.copySign(Math.sqrt(discriminant), c[1]));
                roots.add(q / c[2] + 0.0);
                // q is not 0: the square root is positive and has the sign of c₁
                roots.add(c[0] / q + 0.0);
            }
            roots.sort(Double::compare);
        }
        return roots;
    }

    /**
     * {@return the roots of a polynomial of degree 3 or more, given the roots of its derivative:
     * at most one in each piece between neighbouring critical points, found by bisection, plus
     * the critical points where the polynomial is also 0}
     */
    private static List<Double> rootsBetween(final Coefficients p, final List<Double> criticalPoints,
            final double tolerance) {
        final double[] c = p.high;
        final int degree = p.degree();
        // Every root is within 2·max |cᵢ / cₙ|^(1/(n - i)) of 0 (Fujiwara's bound), which, unlike
        // 1 + max |cᵢ / cₙ|, is about the size of the roots: x³ + 10¹²⁰ gives 2·10⁴⁰, not 10¹²⁰,
        // whose cube would overflow
        double bound = 0;
        for (int i = 0; i < degree; i++) {
            bound = Math.max(bound, 2 * Math.pow(Math.abs(c[i] / c[degree]), 1.0 / (degree - i)));
        }
        if (bound == 0) {
            // only xⁿ, whose one root is 0
            bound = 1;
        }
        final List<Double> points = new ArrayList<>();
        points.add(-bound);
        points.addAll(criticalPoints);
        points.add(bound);
        final double[] values = points.stream().mapToDouble(p::value).toArray();
        final List<Double> roots = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            final double point = points.get(i);
            // a value too large for a double is infinite, and so is its scale: it is not 0
            if (Math.abs(values[i]) < tolerance * p.scale(point)) {
                values[i] = 0;
            }
            if (values[i] == 0) {
                roots.add(point + 0.0);
            } else if (i > 0 && values[i - 1] * Math.signum(values[i]) < 0) {
                // A sign change with no root at either end: exactly one root inside
                roots.add(bisect(p, points.get(i - 1), point, values[i - 1]) + 0.0);
            }
        }
        roots.sort(Double::compare);
        return roots;
    }

    /** Bisects [low, high], where p changes sign, down to the precision of a double. */
    private static double bisect(final Coefficients p, double low, double high, final double lowValue) {
        final boolean lowIsNegative = lowValue < 0;
        while (true) {
            final double middle = low + (high - low) / 2;
            if (middle <= low || middle >= high) {
                return middle;
            }
            final double value = p.value(middle);
            if (value == 0) {
                return middle;
            }
            if ((value < 0) == lowIsNegative) {
                low = middle;
            } else {
                high = middle;
            }
        }
    }
}
