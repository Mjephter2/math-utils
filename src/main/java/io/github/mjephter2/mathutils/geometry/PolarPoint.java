package io.github.mjephter2.mathutils.geometry;

import io.github.mjephter2.mathutils.core.Latex;

/**
 * A point in polar coordinates (r, θ): the point at distance r from the origin, in the direction
 * that makes angle θ, in radians, with the positive x-axis, turning counterclockwise.
 *
 * <p>Many pairs name the same point: (1, 0) and (1, 2π) do, and so does (-1, π), since a negative
 * r goes the opposite way. {@link #normalized()} gives the one with r &ge; 0 and θ in [0, 2π).
 * A coordinate of -0.0 is stored as 0.0.
 *
 * @param r the distance from the origin, negative to go the opposite way; finite
 * @param theta the angle θ in radians; finite
 */
public record PolarPoint(double r, double theta) {

    private static final double FULL_TURN = 2 * Math.PI;

    /**
     * Checks that both coordinates are finite.
     * @param r the distance from the origin
     * @param theta the angle in radians
     * @throws IllegalArgumentException when a coordinate is NaN (not a number) or infinite
     */
    public PolarPoint {
        if (!Double.isFinite(r) || !Double.isFinite(theta)) {
            throw new IllegalArgumentException("A polar point's coordinates must be finite, but got (" + r + ", "
                    + theta + ")");
        }
        // Adding 0.0 turns -0.0 into 0.0 and leaves every other value as it is.
        r = r + 0.0;
        theta = theta + 0.0;
    }

    /**
     * {@return the point in polar coordinates, with r &ge; 0 and θ in [0, 2π); the origin is (0, 0)}
     * @param point the point in x and y
     * @throws NullPointerException when the point is null
     */
    public static PolarPoint of(final Point2D point) {
        return new PolarPoint(Math.hypot(point.x(), point.y()), angle(Math.atan2(point.y(), point.x())));
    }

    /**
     * {@return the point in x and y: (r cos θ, r sin θ)}
     */
    public Point2D toPoint2D() {
        return new Point2D(this.r * Math.cos(this.theta), this.r * Math.sin(this.theta));
    }

    /**
     * {@return the same point with r &ge; 0 and θ in [0, 2π); the origin has θ = 0}
     */
    public PolarPoint normalized() {
        if (this.r == 0) {
            return new PolarPoint(0, 0);
        }
        return this.r > 0 ? new PolarPoint(this.r, angle(this.theta))
                : new PolarPoint(-this.r, angle(this.theta + Math.PI));
    }

    /** {@return the angle moved into [0, 2π)} */
    private static double angle(final double theta) {
        final double turned = theta % FULL_TURN;
        final double positive = turned < 0 ? turned + FULL_TURN : turned;
        // A tiny negative angle comes out as 2π itself after adding a full turn.
        return positive >= FULL_TURN ? 0 : positive + 0.0;
    }

    /**
     * {@return the point as text, such as "(2, 0.5)"} Numbers are written as
     * {@link Latex#plainNumber(double)} writes them.
     */
    @Override
    public String toString() {
        return "(" + Latex.plainNumber(this.r) + ", " + Latex.plainNumber(this.theta) + ")";
    }
}
