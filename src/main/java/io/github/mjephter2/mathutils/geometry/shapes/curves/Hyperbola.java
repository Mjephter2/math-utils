package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;

import java.util.List;
import java.util.Objects;

import static java.lang.Math.PI;

/**
 * A hyperbola, given by its center (h, k), its semi-axes a and b, and the angle θ it is turned by.
 *
 * <p>Before it is turned, the hyperbola is (x - h)^2/a^2 - (y - k)^2/b^2 = 1: its two branches open
 * left and right, its vertices are a from the center along the x-axis, and its asymptotes have
 * slopes ±b/a. It is then turned counterclockwise by θ radians about its center. Turning a
 * hyperbola by π gives the same hyperbola, so the angle is kept in [0, π).
 * {@link #vertical} makes the hyperbola (y - k)^2/a^2 - (x - h)^2/b^2 = 1, whose branches open up
 * and down.
 *
 * <p>A hyperbola is the set of points whose distances to its two foci differ by 2a.
 */
public final class Hyperbola implements Conic {

    /**
     * How far the difference of a point's distances to the foci may be from 2a, relative to the
     * larger of 1 and the point's distance to the farther focus, for the point to count as on the
     * hyperbola.
     */
    private static final double TOLERANCE = 1e-9;

    private final Point2D center;
    private final double a;
    private final double b;
    private final double rotation;

    /**
     * A hyperbola that is not turned: (x - h)^2/a^2 - (y - k)^2/b^2 = 1.
     * @param center the center (h, k)
     * @param a the semi-transverse axis, from the center to each vertex; positive and finite
     * @param b the semi-conjugate axis; positive and finite
     * @throws NullPointerException when the center is null
     * @throws IllegalArgumentException when a semi-axis is not positive or not finite
     */
    public Hyperbola(final Point2D center, final double a, final double b) {
        this(center, a, b, 0);
    }

    /**
     * A hyperbola with semi-axes a and b, turned counterclockwise by the given angle about its
     * center.
     * @param center the center (h, k)
     * @param a the semi-transverse axis, from the center to each vertex; positive and finite
     * @param b the semi-conjugate axis; positive and finite
     * @param rotation the angle the hyperbola is turned by, in radians; finite
     * @throws NullPointerException when the center is null
     * @throws IllegalArgumentException when a semi-axis is not positive or not finite, or the
     * angle is not finite
     */
    public Hyperbola(final Point2D center, final double a, final double b, final double rotation) {
        this.center = Objects.requireNonNull(center, "center");
        requireLength("a", a);
        requireLength("b", b);
        if (!Double.isFinite(rotation)) {
            throw new IllegalArgumentException("A hyperbola's rotation must be finite, but got " + rotation);
        }
        this.a = a;
        this.b = b;
        this.rotation = normalize(rotation);
    }

    /**
     * {@return the hyperbola (y - k)^2/a^2 - (x - h)^2/b^2 = 1, whose branches open up and down}
     * @param center the center (h, k)
     * @param a the semi-transverse axis, from the center to each vertex; positive and finite
     * @param b the semi-conjugate axis; positive and finite
     * @throws NullPointerException when the center is null
     * @throws IllegalArgumentException when a semi-axis is not positive or not finite
     */
    public static Hyperbola vertical(final Point2D center, final double a, final double b) {
        return new Hyperbola(center, a, b, PI / 2);
    }

    private static void requireLength(final String name, final double length) {
        if (!(length > 0) || !Double.isFinite(length)) {
            throw new IllegalArgumentException("A hyperbola's semi-axis " + name
                    + " must be positive and finite, but got " + length);
        }
    }

    /**
     * {@return the angle in [0, π) that turns the hyperbola the same way as the given angle}
     */
    private static double normalize(final double rotation) {
        double angle = rotation % PI;
        if (angle < 0) {
            angle += PI;
        }
        // Rounding can leave an angle just below 0 at π itself; adding 0.0 turns -0.0 into 0.0.
        return angle >= PI ? 0 : angle + 0.0;
    }

    /**
     * {@return the center of the hyperbola}
     */
    public Point2D center() {
        return this.center;
    }

    /**
     * {@return the semi-transverse axis a: the distance from the center to each vertex}
     */
    public double a() {
        return this.a;
    }

    /**
     * {@return the semi-conjugate axis b}
     */
    public double b() {
        return this.b;
    }

    /**
     * {@return the angle the hyperbola is turned by, in radians, in [0, π)}
     */
    public double rotation() {
        return this.rotation;
    }

    /**
     * {@return the distance from the center to each focus, √(a^2 + b^2)}
     */
    public double focalDistance() {
        return Math.hypot(this.a, this.b);
    }

    /**
     * {@return the eccentricity of the hyperbola, √(1 + (b/a)^2): always more than 1}
     */
    public double eccentricity() {
        return Math.hypot(1, this.b / this.a);
    }

    /**
     * {@return the two foci, on the transverse axis at the focal distance on either side of the
     * center}
     */
    public List<Point2D> foci() {
        return this.pairOnAxis(this.focalDistance());
    }

    /**
     * {@return the two vertices, on the transverse axis at distance a on either side of the center}
     */
    public List<Point2D> vertices() {
        return this.pairOnAxis(this.a);
    }

    private List<Point2D> pairOnAxis(final double distance) {
        final double dx = distance * Math.cos(this.rotation);
        final double dy = distance * Math.sin(this.rotation);
        return List.of(this.center.translate(-dx, -dy), this.center.translate(dx, dy));
    }

    /**
     * {@return the angles of the two asymptotes, in radians in [0, π)} The asymptotes are the
     * lines through the center that the branches approach; before the hyperbola is turned their
     * slopes are ±b/a.
     */
    public List<Double> asymptoteAngles() {
        final double spread = Math.atan2(this.b, this.a);
        return List.of(normalize(this.rotation - spread), normalize(this.rotation + spread));
    }

    /**
     * {@return the point of the branch on the side the hyperbola is turned toward at parameter t}
     * Before the hyperbola is turned the point is (h + a·cosh t, k + b·sinh t), on the right-hand
     * branch; it is then turned with the hyperbola.
     * @param t the parameter; finite
     * @throws IllegalArgumentException when t is not finite, or the point is too far away for
     * its coordinates to be finite
     */
    public Point2D pointAt(final double t) {
        return this.branchPoint(t, 1);
    }

    /**
     * {@return the point of the other branch at parameter t} Before the hyperbola is turned the
     * point is (h - a·cosh t, k + b·sinh t), on the left-hand branch.
     * @param t the parameter; finite
     * @throws IllegalArgumentException when t is not finite, or the point is too far away for
     * its coordinates to be finite
     */
    public Point2D otherBranchPointAt(final double t) {
        return this.branchPoint(t, -1);
    }

    private Point2D branchPoint(final double t, final int side) {
        if (!Double.isFinite(t)) {
            throw new IllegalArgumentException("The parameter must be finite, but got " + t);
        }
        final double u = side * this.a * Math.cosh(t);
        final double v = this.b * Math.sinh(t);
        final double cos = Math.cos(this.rotation);
        final double sin = Math.sin(this.rotation);
        return this.center.translate(u * cos - v * sin, u * sin + v * cos);
    }

    /**
     * {@return whether the point is inside a branch of the hyperbola or on it: on a focus's side
     * of the branch, where the distances to the foci differ by at least 2a} See
     * {@link #isOnHyperbola} for when a point counts as on it.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    @Override
    public boolean contains(final Point2D point) {
        final List<Point2D> foci = this.foci();
        final double first = point.distanceTo(foci.get(0));
        final double second = point.distanceTo(foci.get(1));
        return Math.abs(first - second) - 2 * this.a >= -TOLERANCE * Math.max(1, Math.max(first, second));
    }

    /**
     * {@return whether the point is on the hyperbola} It is when the difference of its distances
     * to the foci is within 10^-9 times the larger of 1 and its distance to the farther focus of
     * 2a.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public boolean isOnHyperbola(final Point2D point) {
        final List<Point2D> foci = this.foci();
        final double first = point.distanceTo(foci.get(0));
        final double second = point.distanceTo(foci.get(1));
        return Math.abs(Math.abs(first - second) - 2 * this.a) <= TOLERANCE * Math.max(1, Math.max(first, second));
    }

    /**
     * {@return whether the other object is a hyperbola with the same center, semi-axes and angle}
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof Hyperbola hyperbola
                && this.center.equals(hyperbola.center)
                && Double.compare(this.a, hyperbola.a) == 0
                && Double.compare(this.b, hyperbola.b) == 0
                && Double.compare(this.rotation, hyperbola.rotation) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.center, this.a, this.b, this.rotation);
    }

    /**
     * {@return the hyperbola's equation, such as "(x - 1)^2/9 - (y + 2)^2/4 = 1", or for one that
     * opens up and down "(y + 2)^2/9 - (x - 1)^2/4 = 1"} Squares are written as
     * {@link Circle#toString()} writes r^2. Any other turned hyperbola, whose equation has an xy
     * term, is described instead, such as "hyperbola with center (1, 2), semi-axes a = 3 and
     * b = 2, turned by 0.5 radians".
     */
    @Override
    public String toString() {
        if (this.rotation == 0) {
            return this.equation("x", this.center.x(), "y", this.center.y());
        }
        if (this.rotation == PI / 2) {
            return this.equation("y", this.center.y(), "x", this.center.x());
        }
        return "hyperbola with center " + this.center + ", semi-axes a = " + Latex.plainNumber(this.a)
                + " and b = " + Latex.plainNumber(this.b) + ", turned by "
                + Latex.plainNumber(this.rotation) + " radians";
    }

    private String equation(final String first, final double firstShift, final String second,
                            final double secondShift) {
        return CurveText.shiftedSquare(first, firstShift) + "/" + CurveText.square(this.a) + " - "
                + CurveText.shiftedSquare(second, secondShift) + "/" + CurveText.square(this.b) + " = 1";
    }
}
