package io.github.mjephter2.mathutils.geometry;

import io.github.mjephter2.mathutils.core.Latex;

/**
 * A point (x, y) in the plane.
 *
 * <p>A coordinate of -0.0 is stored as 0.0, so (-0.0, 1) and (0, 1) are the same point.
 *
 * @param x the x-coordinate; finite
 * @param y the y-coordinate; finite
 */
public record Point2D(double x, double y) {

    /**
     * The origin, (0, 0).
     */
    public static final Point2D ORIGIN = new Point2D(0, 0);

    /**
     * Checks that both coordinates are finite.
     * @param x the x-coordinate; finite
     * @param y the y-coordinate; finite
     * @throws IllegalArgumentException when a coordinate is NaN (not a number) or infinite
     */
    public Point2D {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("A point's coordinates must be finite, but got (" + x + ", " + y + ")");
        }
        // Adding 0.0 turns -0.0 into 0.0 and leaves every other value as it is.
        x = x + 0.0;
        y = y + 0.0;
    }

    /**
     * {@return the distance from this point to the other point}
     * @param other the other point
     * @throws NullPointerException when the other point is null
     */
    public double distanceTo(final Point2D other) {
        return Math.hypot(other.x - this.x, other.y - this.y);
    }

    /**
     * {@return the point moved by dx along the x-axis and dy along the y-axis}
     * @param dx how far to move along the x-axis
     * @param dy how far to move along the y-axis
     * @throws IllegalArgumentException when a coordinate of the moved point is not finite
     */
    public Point2D translate(final double dx, final double dy) {
        return new Point2D(this.x + dx, this.y + dy);
    }

    /**
     * {@return the point as text, such as "(1, -2.5)"} Numbers are written as
     * {@link Latex#plainNumber(double)} writes them.
     */
    @Override
    public String toString() {
        return "(" + Latex.plainNumber(this.x) + ", " + Latex.plainNumber(this.y) + ")";
    }
}
