package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;

/**
 * A straight line in the plane, given by its equation ax + by = c, such as 2x - y = 3.
 *
 * <p>The same line has many equations (2x - y = 3 and 4x - 2y = 6); this record keeps the one it
 * was given, so two records for the same line need not be equal. A coefficient of -0.0 is stored
 * as 0.0.
 *
 * @param a the coefficient of x
 * @param b the coefficient of y
 * @param c the right side
 */
public record Line(double a, double b, double c) {

    /**
     * Below this, relative to the line's size, a point's distance from the line counts as 0.
     */
    private static final double TOLERANCE = 1e-9;

    /**
     * Checks that every coefficient is finite and that a and b are not both 0.
     * @param a the coefficient of x
     * @param b the coefficient of y
     * @param c the right side
     * @throws IllegalArgumentException when a coefficient is NaN (not a number) or infinite, or
     * a and b are both 0, as the equation is then not a line
     */
    public Line {
        if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c)) {
            throw new IllegalArgumentException("A line's coefficients must be finite, but got " + a + ", " + b
                    + " and " + c);
        }
        if (a == 0 && b == 0) {
            throw new IllegalArgumentException("A line's equation needs an x or y term");
        }
        // Adding 0.0 turns -0.0 into 0.0 and leaves every other value as it is.
        a = a + 0.0;
        b = b + 0.0;
        c = c + 0.0;
    }

    /**
     * {@return the line through two points, as (y2 - y1)x - (x2 - x1)y = (y2 - y1)x1 - (x2 - x1)y1}
     * @param first a point on the line
     * @param second another point on the line
     * @throws IllegalArgumentException when the points are the same, or the coefficients are not finite
     * @throws NullPointerException when a point is null
     */
    public static Line through(final Point2D first, final Point2D second) {
        if (first.equals(second)) {
            throw new IllegalArgumentException("A line needs two different points, but got " + first + " twice");
        }
        final double a = second.y() - first.y();
        final double b = first.x() - second.x();
        return new Line(a, b, a * first.x() + b * first.y());
    }

    /**
     * {@return the line y = mx + k}
     * @param slope the slope m
     * @param intercept where the line crosses the y-axis, k
     * @throws IllegalArgumentException when a value is not finite
     */
    public static Line ofSlope(final double slope, final double intercept) {
        return new Line(-slope, 1, intercept);
    }

    /**
     * {@return whether the point is on the line, allowing for rounding}
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public boolean contains(final Point2D point) {
        final double scale = Math.max(1, Math.abs(this.c) + Math.abs(this.a * point.x()) + Math.abs(this.b * point.y()));
        return Math.abs(this.a * point.x() + this.b * point.y() - this.c) <= TOLERANCE * scale;
    }

    /**
     * {@return the line's equation as text, such as "2x - y = 3"} Numbers are written as
     * {@link Latex#plainNumber(double)} writes them.
     */
    @Override
    public String toString() {
        final String left;
        if (this.a == 0) {
            left = coefficient(this.b, "y");
        } else if (this.b == 0) {
            left = coefficient(this.a, "x");
        } else {
            final String second = coefficient(Math.abs(this.b), "y");
            left = coefficient(this.a, "x") + (this.b < 0 ? " - " : " + ") + second;
        }
        return left + " = " + Latex.plainNumber(this.c);
    }

    private static String coefficient(final double value, final String variable) {
        if (value == 1) {
            return variable;
        }
        if (value == -1) {
            return "-" + variable;
        }
        final String number = Latex.plainNumber(value);
        return (number.contains("/") ? "(" + number + ")" : number) + variable;
    }
}
