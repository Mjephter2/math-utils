package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;

import java.util.Objects;

import static java.lang.Math.PI;

/**
 * A circle, given by its center and radius: the points at distance r from the center (h, k), so
 * those that satisfy (x - h)^2 + (y - k)^2 = r^2.
 */
public final class Circle implements ClosedCurve {

    /**
     * How far a point may be from the circle, relative to the larger of 1 and the radius, and
     * still count as on it.
     */
    private static final double TOLERANCE = 1e-9;

    /**
     * The center of the circle.
     */
    private final Point2D center;

    /**
     * The radius of the circle.
     */
    private final double radius;

    /**
     * A circle with the given radius, centered at the origin.
     * @param radius the radius of the circle; positive and finite
     * @throws IllegalArgumentException when the radius is not positive or not finite
     */
    public Circle(final double radius) {
        this(Point2D.ORIGIN, radius);
    }

    /**
     * A circle with the given center and radius.
     * @param center the center of the circle
     * @param radius the radius of the circle; positive and finite
     * @throws NullPointerException when the center is null
     * @throws IllegalArgumentException when the radius is not positive or not finite
     */
    public Circle(final Point2D center, final double radius) {
        this.center = Objects.requireNonNull(center, "center");
        if (!(radius > 0) || !Double.isFinite(radius)) {
            throw new IllegalArgumentException("A circle's radius must be positive and finite, but got " + radius);
        }
        this.radius = radius;
    }

    /**
     * {@return the center of the circle}
     */
    public Point2D center() {
        return this.center;
    }

    /**
     * {@return the radius of the circle}
     */
    public double radius() {
        return this.radius;
    }

    /**
     * {@return the diameter of the circle, twice its radius}
     */
    public double diameter() {
        return 2 * this.radius;
    }

    @Override
    public double perimeter() {
        return 2 * PI * this.radius;
    }

    @Override
    public double area() {
        return PI * this.radius * this.radius;
    }

    /**
     * {@return whether the point is inside the circle or on it} A point counts as on the circle
     * when its distance from the center differs from the radius by at most 10^-9 times the larger
     * of 1 and the radius.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public boolean contains(final Point2D point) {
        return this.center.distanceTo(point) - this.radius <= this.tolerance();
    }

    /**
     * {@return whether the point is on the circle} It is when its distance from the center differs
     * from the radius by at most 10^-9 times the larger of 1 and the radius.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public boolean isOnCircle(final Point2D point) {
        return Math.abs(this.center.distanceTo(point) - this.radius) <= this.tolerance();
    }

    /**
     * {@return the point on the circle at the given angle} The angle is in radians, measured
     * counterclockwise from the direction of the positive x-axis, so the point is
     * (h + r·cos(angle), k + r·sin(angle)).
     * @param angle the angle in radians; finite
     * @throws IllegalArgumentException when the angle is not finite
     */
    public Point2D pointAt(final double angle) {
        if (!Double.isFinite(angle)) {
            throw new IllegalArgumentException("The angle must be finite, but got " + angle);
        }
        return new Point2D(this.center.x() + this.radius * Math.cos(angle),
                this.center.y() + this.radius * Math.sin(angle));
    }

    private double tolerance() {
        return TOLERANCE * Math.max(1, this.radius);
    }

    /**
     * {@return whether the other object is a circle with the same center and radius}
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof Circle circle
                && this.center.equals(circle.center)
                && Double.compare(this.radius, circle.radius) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.center, this.radius);
    }

    /**
     * {@return the circle's equation, such as "(x - 1)^2 + (y + 2)^2 = 9" or "x^2 + y^2 = 4"}
     * The right side is r^2 written out when it has at most four decimal places, and otherwise the
     * radius squared, such as "x^2 + y^2 = 1.4142135623730951^2". Numbers are written as
     * {@link Latex#plainNumber(double)} writes them.
     */
    @Override
    public String toString() {
        final double square = this.radius * this.radius;
        final String rightSide = Double.isFinite(square) && Latex.isShort(square)
                ? Latex.plainNumber(square)
                : Latex.plainNumber(this.radius) + "^2";
        return square("x", this.center.x()) + " + " + square("y", this.center.y()) + " = " + rightSide;
    }

    private static String square(final String variable, final double shift) {
        if (shift == 0) {
            return variable + "^2";
        }
        final String sign = shift > 0 ? " - " : " + ";
        return "(" + variable + sign + Latex.plainNumber(Math.abs(shift)) + ")^2";
    }
}
