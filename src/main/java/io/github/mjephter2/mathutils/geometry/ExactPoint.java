package io.github.mjephter2.mathutils.geometry;

import io.github.mjephter2.mathutils.core.ExactNumber;

import java.util.Objects;

/**
 * A point (x, y) in the plane whose coordinates are kept exactly, as fractions or as fractions
 * with one square root in them, such as (1 + √2, 3) or (-1/2, √3/2).
 *
 * @param x the x-coordinate
 * @param y the y-coordinate
 */
public record ExactPoint(ExactNumber x, ExactNumber y) {

    /**
     * Checks that both coordinates are given.
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @throws NullPointerException when a coordinate is null
     */
    public ExactPoint {
        Objects.requireNonNull(x, "x");
        Objects.requireNonNull(y, "y");
    }

    /**
     * {@return the point with these coordinates, each read as {@link ExactNumber#of(double)} reads it}
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public static ExactPoint of(final Point2D point) {
        return new ExactPoint(ExactNumber.of(point.x()), ExactNumber.of(point.y()));
    }

    /**
     * {@return the point with its coordinates rounded to the nearest doubles}
     */
    public Point2D toPoint2D() {
        return new Point2D(this.x.doubleValue(), this.y.doubleValue());
    }

    /**
     * {@return the point as LaTeX, such as {@code \left(1 + \sqrt{2}, 3\right)}}
     */
    public String toLatex() {
        return "\\left(" + this.x.toLatex() + ", " + this.y.toLatex() + "\\right)";
    }

    /**
     * {@return the point as text, such as "(1 + √2, 3)"}
     */
    @Override
    public String toString() {
        return "(" + this.x + ", " + this.y + ")";
    }
}
