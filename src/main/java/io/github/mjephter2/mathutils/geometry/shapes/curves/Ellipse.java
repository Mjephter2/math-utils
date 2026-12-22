package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;

import java.util.List;
import java.util.Objects;

import static java.lang.Math.PI;

/**
 * An ellipse (an oval), given by its center (h, k), its two semi-axes a and b, and the angle θ it
 * is turned by.
 *
 * <p>Before it is turned, the ellipse is (x - h)^2/a^2 + (y - k)^2/b^2 = 1: a is half its width
 * along the x-axis and b half its height along the y-axis. It is then turned counterclockwise by θ
 * radians about its center. Either semi-axis may be the longer one; {@link #semiMajorAxis()} and
 * {@link #semiMinorAxis()} give them by length. When a = b the ellipse is a circle.
 *
 * <p>Turning an ellipse by π gives the same ellipse, so the angle is kept in [0, π), and a circle's
 * angle is always 0.
 */
public final class Ellipse implements ClosedCurve, Conic {

    /**
     * How far from 1 the left side of the ellipse's equation may be at a point that counts as on
     * the ellipse.
     */
    private static final double TOLERANCE = 1e-9;

    /**
     * The steps the arithmetic-geometric mean takes. It converges quadratically, so 13 steps reach
     * full double precision even for semi-axes 10^323 times apart; once it has, each further step
     * adds nothing.
     */
    private static final int AGM_STEPS = 16;

    private final Point2D center;
    private final double a;
    private final double b;
    private final double rotation;

    /**
     * An ellipse that is not turned: (x - h)^2/a^2 + (y - k)^2/b^2 = 1.
     * @param center the center (h, k)
     * @param a the semi-axis along the x-axis; positive and finite
     * @param b the semi-axis along the y-axis; positive and finite
     * @throws NullPointerException when the center is null
     * @throws IllegalArgumentException when a semi-axis is not positive or not finite
     */
    public Ellipse(final Point2D center, final double a, final double b) {
        this(center, a, b, 0);
    }

    /**
     * An ellipse with semi-axes a and b, turned counterclockwise by the given angle about its
     * center.
     * @param center the center (h, k)
     * @param a the semi-axis along the x-axis before the ellipse is turned; positive and finite
     * @param b the semi-axis along the y-axis before the ellipse is turned; positive and finite
     * @param rotation the angle the ellipse is turned by, in radians; finite
     * @throws NullPointerException when the center is null
     * @throws IllegalArgumentException when a semi-axis is not positive or not finite, or the
     * angle is not finite
     */
    public Ellipse(final Point2D center, final double a, final double b, final double rotation) {
        this.center = Objects.requireNonNull(center, "center");
        requireLength("a", a);
        requireLength("b", b);
        if (!Double.isFinite(rotation)) {
            throw new IllegalArgumentException("An ellipse's rotation must be finite, but got " + rotation);
        }
        this.a = a;
        this.b = b;
        this.rotation = a == b ? 0 : normalize(rotation);
    }

    private static void requireLength(final String name, final double length) {
        if (!(length > 0) || !Double.isFinite(length)) {
            throw new IllegalArgumentException("An ellipse's semi-axis " + name
                    + " must be positive and finite, but got " + length);
        }
    }

    /**
     * {@return the angle in [0, π) that turns the ellipse the same way as the given angle}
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
     * {@return the center of the ellipse}
     */
    public Point2D center() {
        return this.center;
    }

    /**
     * {@return the semi-axis a: half the ellipse's width along the x-axis before it is turned}
     */
    public double a() {
        return this.a;
    }

    /**
     * {@return the semi-axis b: half the ellipse's height along the y-axis before it is turned}
     */
    public double b() {
        return this.b;
    }

    /**
     * {@return the angle the ellipse is turned by, in radians, in [0, π)}
     */
    public double rotation() {
        return this.rotation;
    }

    /**
     * {@return the longer semi-axis: half the length of the major axis}
     */
    public double semiMajorAxis() {
        return Math.max(this.a, this.b);
    }

    /**
     * {@return the shorter semi-axis: half the length of the minor axis}
     */
    public double semiMinorAxis() {
        return Math.min(this.a, this.b);
    }

    /**
     * {@return whether the ellipse is a circle: its semi-axes are equal}
     */
    public boolean isCircle() {
        return this.a == this.b;
    }

    /**
     * {@return the area of the ellipse, π·a·b}
     */
    @Override
    public double area() {
        return PI * this.a * this.b;
    }

    /**
     * {@return the perimeter (circumference) of the ellipse, to full double precision} There is no
     * formula for it in elementary functions; it is found with the arithmetic-geometric mean
     * (AGM), which gives the complete elliptic integral it equals in a few steps.
     */
    @Override
    public double perimeter() {
        // With a_0 = a, b_0 = b, a_(n+1) = (a_n + b_n)/2, b_(n+1) = √(a_n·b_n) and
        // c_n = (a_(n-1) - b_(n-1))/2 (c_0^2 = a^2 - b^2), the perimeter is
        // 2π/AGM(a, b) · (a^2 - Σ 2^(n-1)·c_n^2). Scaling by the major semi-axis keeps the squares
        // from overflowing.
        final double scale = this.semiMajorAxis();
        double x = 1;
        double y = this.semiMinorAxis() / scale;
        double sum = (1 - y) * (1 + y) / 2;
        double weight = 0.5;
        for (int step = 0; step < AGM_STEPS; step++) {
            final double c = (x - y) / 2;
            final double nextX = (x + y) / 2;
            y = Math.sqrt(x * y);
            x = nextX;
            weight *= 2;
            sum += weight * c * c;
        }
        return 2 * PI * (1 - sum) / x * scale;
    }

    /**
     * {@return the eccentricity of the ellipse, √(1 - (minor/major)^2): 0 for a circle and closer
     * to 1 the flatter the ellipse is}
     */
    public double eccentricity() {
        final double ratio = this.semiMinorAxis() / this.semiMajorAxis();
        return Math.sqrt((1 - ratio) * (1 + ratio));
    }

    /**
     * {@return the distance from the center to each focus, √(major^2 - minor^2)}
     */
    public double focalDistance() {
        return this.semiMajorAxis() * this.eccentricity();
    }

    /**
     * {@return the two foci of the ellipse, on its major axis at the focal distance on either side
     * of the center} For a circle both are the center.
     */
    public List<Point2D> foci() {
        return this.pairOnMajorAxis(this.focalDistance());
    }

    /**
     * {@return the two vertices of the ellipse: the ends of its major axis}
     */
    public List<Point2D> vertices() {
        return this.pairOnMajorAxis(this.semiMajorAxis());
    }

    /**
     * {@return the two co-vertices of the ellipse: the ends of its minor axis}
     */
    public List<Point2D> coVertices() {
        final double angle = this.majorAxisAngle() + PI / 2;
        return this.pairAlong(angle, this.semiMinorAxis());
    }

    private List<Point2D> pairOnMajorAxis(final double distance) {
        return this.pairAlong(this.majorAxisAngle(), distance);
    }

    private double majorAxisAngle() {
        return this.a >= this.b ? this.rotation : this.rotation + PI / 2;
    }

    private List<Point2D> pairAlong(final double angle, final double distance) {
        final double dx = distance * Math.cos(angle);
        final double dy = distance * Math.sin(angle);
        return List.of(this.center.translate(-dx, -dy), this.center.translate(dx, dy));
    }

    /**
     * {@return the point of the ellipse at the given parameter t} Before the ellipse is turned the
     * point is (h + a·cos t, k + b·sin t); it is then turned with the ellipse. As t goes from 0 to
     * 2π the point goes once around the ellipse, counterclockwise.
     * @param t the parameter, in radians; finite
     * @throws IllegalArgumentException when t is not finite
     */
    public Point2D pointAt(final double t) {
        if (!Double.isFinite(t)) {
            throw new IllegalArgumentException("The parameter must be finite, but got " + t);
        }
        final double u = this.a * Math.cos(t);
        final double v = this.b * Math.sin(t);
        final double cos = Math.cos(this.rotation);
        final double sin = Math.sin(this.rotation);
        return this.center.translate(u * cos - v * sin, u * sin + v * cos);
    }

    /**
     * {@return whether the point is inside the ellipse or on it} See {@link #isOnEllipse} for when
     * a point counts as on it.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    @Override
    public boolean contains(final Point2D point) {
        return this.level(point) <= 1 + TOLERANCE;
    }

    /**
     * {@return whether the point is on the ellipse} It is when, with the point's coordinates
     * measured along the ellipse's own axes, the left side of the ellipse's equation is within
     * 10^-9 of 1.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public boolean isOnEllipse(final Point2D point) {
        return Math.abs(this.level(point) - 1) <= TOLERANCE;
    }

    /**
     * {@return u^2 + v^2, where u and v are the point's coordinates along the ellipse's own axes,
     * divided by a and b: less than 1 inside the ellipse, 1 on it}
     */
    private double level(final Point2D point) {
        final double dx = point.x() - this.center.x();
        final double dy = point.y() - this.center.y();
        final double cos = Math.cos(this.rotation);
        final double sin = Math.sin(this.rotation);
        final double u = (dx * cos + dy * sin) / this.a;
        final double v = (dy * cos - dx * sin) / this.b;
        return u * u + v * v;
    }

    /**
     * {@return whether the other object is an ellipse with the same center, semi-axes and angle}
     * Turning an ellipse by π/2 and swapping a and b gives the same shape but a different ellipse
     * by this method, as the semi-axes are compared in order.
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof Ellipse ellipse
                && this.center.equals(ellipse.center)
                && Double.compare(this.a, ellipse.a) == 0
                && Double.compare(this.b, ellipse.b) == 0
                && Double.compare(this.rotation, ellipse.rotation) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.center, this.a, this.b, this.rotation);
    }

    /**
     * {@return the ellipse's equation, such as "(x - 1)^2/9 + (y + 2)^2/4 = 1"} Squares are written
     * as {@link Circle#toString()} writes r^2. A turned ellipse, whose equation has an xy term, is
     * described instead, such as "ellipse with center (1, 2), semi-axes a = 3 and b = 2, turned by
     * 0.5 radians".
     */
    @Override
    public String toString() {
        if (this.rotation != 0) {
            return "ellipse with center " + this.center + ", semi-axes a = " + Latex.plainNumber(this.a)
                    + " and b = " + Latex.plainNumber(this.b) + ", turned by "
                    + Latex.plainNumber(this.rotation) + " radians";
        }
        return CurveText.shiftedSquare("x", this.center.x()) + "/" + CurveText.square(this.a) + " + "
                + CurveText.shiftedSquare("y", this.center.y()) + "/" + CurveText.square(this.b) + " = 1";
    }
}
