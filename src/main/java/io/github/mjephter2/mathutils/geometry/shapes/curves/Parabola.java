package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;

import java.util.Objects;

import static java.lang.Math.PI;

/**
 * A parabola, given by its vertex, its focal length p and the direction it opens in.
 *
 * <p>A parabola is the set of points as far from a point, its focus, as from a line, its
 * directrix. The vertex is halfway between them, at distance p from each; the parabola opens away
 * from the directrix, toward the focus.
 *
 * <p>The direction is the angle, in radians counterclockwise from the positive x-axis, that the
 * parabola opens toward: π/2 opens up, 3π/2 down, 0 right and π left. It is kept in [0, 2π).
 * {@link #vertical} and {@link #horizontal} make the parabolas of the familiar equations
 * (x - h)^2 = 4p(y - k) and (y - k)^2 = 4p(x - h).
 */
public final class Parabola implements Conic {

    /**
     * How far apart a point's distances to the focus and to the directrix may be, relative to the
     * larger of 1 and the distance to the focus, for the point to count as on the parabola.
     */
    private static final double TOLERANCE = 1e-9;

    private static final double UP = PI / 2;
    private static final double DOWN = 3 * PI / 2;
    private static final double RIGHT = 0;
    private static final double LEFT = PI;

    private final Point2D vertex;
    private final double focalLength;
    private final double direction;

    /**
     * A parabola with the given vertex and focal length that opens toward the given direction.
     * @param vertex the vertex
     * @param focalLength the focal length p, the distance from the vertex to the focus; positive
     * and finite
     * @param direction the angle the parabola opens toward, in radians counterclockwise from the
     * positive x-axis; finite
     * @throws NullPointerException when the vertex is null
     * @throws IllegalArgumentException when the focal length is not positive or not finite, or
     * the direction is not finite
     */
    public Parabola(final Point2D vertex, final double focalLength, final double direction) {
        this.vertex = Objects.requireNonNull(vertex, "vertex");
        if (!(focalLength > 0) || !Double.isFinite(focalLength)) {
            throw new IllegalArgumentException("A parabola's focal length must be positive and finite, but got "
                    + focalLength);
        }
        if (!Double.isFinite(direction)) {
            throw new IllegalArgumentException("A parabola's direction must be finite, but got " + direction);
        }
        this.focalLength = focalLength;
        this.direction = normalize(direction);
    }

    /**
     * {@return the parabola (x - h)^2 = 4p(y - k), with vertex (h, k)} It opens up when p is
     * positive and down when p is negative.
     * @param vertex the vertex (h, k)
     * @param p the signed focal length; not zero, and finite
     * @throws NullPointerException when the vertex is null
     * @throws IllegalArgumentException when p is zero or not finite
     */
    public static Parabola vertical(final Point2D vertex, final double p) {
        return new Parabola(vertex, Math.abs(p), p < 0 ? DOWN : UP);
    }

    /**
     * {@return the parabola (y - k)^2 = 4p(x - h), with vertex (h, k)} It opens right when p is
     * positive and left when p is negative.
     * @param vertex the vertex (h, k)
     * @param p the signed focal length; not zero, and finite
     * @throws NullPointerException when the vertex is null
     * @throws IllegalArgumentException when p is zero or not finite
     */
    public static Parabola horizontal(final Point2D vertex, final double p) {
        return new Parabola(vertex, Math.abs(p), p < 0 ? LEFT : RIGHT);
    }

    /**
     * {@return the angle in [0, 2π) that points the same way as the given angle}
     */
    private static double normalize(final double angle) {
        double normalized = angle % (2 * PI);
        if (normalized < 0) {
            normalized += 2 * PI;
        }
        // Rounding can leave an angle just below 0 at 2π itself; adding 0.0 turns -0.0 into 0.0.
        return normalized >= 2 * PI ? 0 : normalized + 0.0;
    }

    /**
     * {@return the vertex of the parabola}
     */
    public Point2D vertex() {
        return this.vertex;
    }

    /**
     * {@return the focal length p: the distance from the vertex to the focus, and from the vertex
     * to the directrix}
     */
    public double focalLength() {
        return this.focalLength;
    }

    /**
     * {@return the angle the parabola opens toward, in radians in [0, 2π)}
     */
    public double direction() {
        return this.direction;
    }

    /**
     * {@return the focus: the point at the focal length from the vertex, in the direction the
     * parabola opens}
     */
    public Point2D focus() {
        return this.vertex.translate(this.focalLength * Math.cos(this.direction),
                this.focalLength * Math.sin(this.direction));
    }

    /**
     * {@return the point where the directrix crosses the parabola's axis: at the focal length
     * from the vertex, away from the direction the parabola opens} The directrix is the line
     * through this point at right angles to the axis.
     */
    public Point2D directrixPoint() {
        return this.vertex.translate(-this.focalLength * Math.cos(this.direction),
                -this.focalLength * Math.sin(this.direction));
    }

    /**
     * {@return the length of the latus rectum, 4p: the chord through the focus at right angles to
     * the axis}
     */
    public double latusRectum() {
        return 4 * this.focalLength;
    }

    /**
     * {@return the point of the parabola at the given parameter t} It is t across the axis from
     * the vertex and t^2/(4p) along it; for an upward parabola that is (h + t, k + t^2/(4p)).
     * @param t the parameter: the signed distance across the axis; finite
     * @throws IllegalArgumentException when t is not finite, or the point is too far away for
     * its coordinates to be finite
     */
    public Point2D pointAt(final double t) {
        if (!Double.isFinite(t)) {
            throw new IllegalArgumentException("The parameter must be finite, but got " + t);
        }
        final double along = t * t / (4 * this.focalLength);
        final double cos = Math.cos(this.direction);
        final double sin = Math.sin(this.direction);
        return this.vertex.translate(along * cos + t * sin, along * sin - t * cos);
    }

    /**
     * {@return whether the point is inside the parabola or on it: on the focus's side, at least
     * as close to the focus as to the directrix} See {@link #isOnParabola} for when a point counts
     * as on it.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    @Override
    public boolean contains(final Point2D point) {
        final double toFocus = point.distanceTo(this.focus());
        return toFocus - this.distanceToDirectrix(point) <= TOLERANCE * Math.max(1, toFocus);
    }

    /**
     * {@return whether the point is on the parabola} It is when its distances to the focus and to
     * the directrix differ by at most 10^-9 times the larger of 1 and the distance to the focus.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public boolean isOnParabola(final Point2D point) {
        final double toFocus = point.distanceTo(this.focus());
        return Math.abs(toFocus - this.distanceToDirectrix(point)) <= TOLERANCE * Math.max(1, toFocus);
    }

    /**
     * {@return the signed distance from the directrix to the point: positive on the focus's side}
     */
    private double distanceToDirectrix(final Point2D point) {
        final double dx = point.x() - this.vertex.x();
        final double dy = point.y() - this.vertex.y();
        return dx * Math.cos(this.direction) + dy * Math.sin(this.direction) + this.focalLength;
    }

    /**
     * {@return whether the other object is a parabola with the same vertex, focal length and
     * direction}
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof Parabola parabola
                && this.vertex.equals(parabola.vertex)
                && Double.compare(this.focalLength, parabola.focalLength) == 0
                && Double.compare(this.direction, parabola.direction) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.vertex, this.focalLength, this.direction);
    }

    /**
     * {@return the parabola's equation, such as "(x - 1)^2 = 8(y + 2)" or "y^2 = -x"} A parabola
     * that opens up, down, right or left has an equation of that form; any other is described
     * instead, such as "parabola with vertex (1, 2), focal length 3, opening toward 0.5 radians".
     */
    @Override
    public String toString() {
        if (this.direction == UP || this.direction == DOWN) {
            return equation("x", this.vertex.x(), "y", this.vertex.y(), this.direction == UP);
        }
        if (this.direction == RIGHT || this.direction == LEFT) {
            return equation("y", this.vertex.y(), "x", this.vertex.x(), this.direction == RIGHT);
        }
        return "parabola with vertex " + this.vertex + ", focal length " + Latex.plainNumber(this.focalLength)
                + ", opening toward " + Latex.plainNumber(this.direction) + " radians";
    }

    private String equation(final String squared, final double squaredShift, final String linear,
                            final double linearShift, final boolean positive) {
        final double coefficient = positive ? 4 * this.focalLength : -4 * this.focalLength;
        final String side = CurveText.shifted(linear, linearShift);
        final String rightSide;
        if (coefficient == 1) {
            rightSide = side;
        } else if (coefficient == -1) {
            rightSide = linearShift == 0 ? "-" + side : "-(" + side + ")";
        } else {
            final String number = Latex.plainNumber(coefficient);
            // A fraction is put in brackets, so 4/3 times y reads "(4/3)y" and not "4/3y".
            final String factor = number.contains("/") ? "(" + number + ")" : number;
            rightSide = factor + (linearShift == 0 ? side : "(" + side + ")");
        }
        return CurveText.shiftedSquare(squared, squaredShift) + " = " + rightSide;
    }
}
