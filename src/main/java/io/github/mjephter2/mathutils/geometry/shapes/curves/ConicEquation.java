package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.Optional;

import static java.lang.Math.PI;

/**
 * The equation of a conic in general form, Ax^2 + Bxy + Cy^2 + Dx + Ey + F = 0.
 *
 * <p>{@link #kind()} says what the equation describes and {@link #shape()} gives the curve, so
 * x^2 + y^2 - 4x + 6y - 3 = 0 is the circle with center (2, -3) and radius 4. The xy term is removed
 * by turning the axes by θ, where tan 2θ = B/(A - C), and the squares are then completed. A
 * coefficient that comes out within 10^-12 of 0, relative to the coefficients it comes from, is
 * taken as 0, so rounding does not turn a parabola into a long, thin ellipse.
 *
 * <p>A coefficient of -0.0 is stored as 0.0.
 *
 * @param a the coefficient A of x^2
 * @param b the coefficient B of xy
 * @param c the coefficient C of y^2
 * @param d the coefficient D of x
 * @param e the coefficient E of y
 * @param f the constant F
 */
public record ConicEquation(double a, double b, double c, double d, double e, double f) {

    /**
     * Below this, relative to the coefficients it is made from, a computed coefficient is 0.
     */
    private static final double ZERO = 1e-12;

    /**
     * Checks that every coefficient is finite and that A, B and C are not all 0.
     * @param a the coefficient A of x^2
     * @param b the coefficient B of xy
     * @param c the coefficient C of y^2
     * @param d the coefficient D of x
     * @param e the coefficient E of y
     * @param f the constant F
     * @throws IllegalArgumentException when a coefficient is NaN (not a number) or infinite, or
     * A, B and C are all 0, as the equation is then not of the second degree
     */
    public ConicEquation {
        for (final double coefficient : new double[] {a, b, c, d, e, f}) {
            if (!Double.isFinite(coefficient)) {
                throw new IllegalArgumentException("A conic's coefficients must be finite, but got " + coefficient);
            }
        }
        if (a == 0 && b == 0 && c == 0) {
            throw new IllegalArgumentException("A conic's equation needs an x^2, xy or y^2 term");
        }
        // Adding 0.0 turns -0.0 into 0.0 and leaves every other value as it is.
        a = a + 0.0;
        b = b + 0.0;
        c = c + 0.0;
        d = d + 0.0;
        e = e + 0.0;
        f = f + 0.0;
    }

    /**
     * {@return the discriminant B^2 - 4AC: negative for an ellipse or circle, 0 for a parabola and
     * positive for a hyperbola, or for the degenerate conics of the same sign}
     */
    public double discriminant() {
        return this.b * this.b - 4 * this.a * this.c;
    }

    /**
     * {@return the value of the left side, Ax^2 + Bxy + Cy^2 + Dx + Ey + F, at the point: 0 on the
     * conic}
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    public double valueAt(final Point2D point) {
        final double x = point.x();
        final double y = point.y();
        return this.a * x * x + this.b * x * y + this.c * y * y + this.d * x + this.e * y + this.f;
    }

    /**
     * {@return what the equation describes: one of the conic sections, or a degenerate conic}
     */
    public ConicKind kind() {
        return this.analyze().kind();
    }

    /**
     * {@return the circle, ellipse, parabola or hyperbola the equation describes, or empty for a
     * degenerate conic} A circle is returned as a {@link Circle} and any other ellipse as an
     * {@link Ellipse}.
     */
    public Optional<Conic> shape() {
        return Optional.ofNullable(this.analyze().shape());
    }

    /**
     * {@return the curve, as {@link #shape()} gives it, with the steps that find it} With no xy
     * term the steps group the x and y terms, complete the squares and read off the curve, with
     * every number exact, so x^2 + y^2 = 7 has radius √7. With an xy term they give the angle
     * that turns the axes to remove it, and the curve with rounded numbers.
     */
    public Solution<Optional<Conic>> shapeWithSteps() {
        return new Solution<>(this.shape(), ConicSteps.of(this));
    }

    private record Analysis(ConicKind kind, Conic shape) {

        static Analysis of(final ConicKind kind) {
            return new Analysis(kind, null);
        }
    }

    private Analysis analyze() {
        // Turning the axes by θ, with x = x'cos θ - y'sin θ and y = x'sin θ + y'cos θ, gives
        // A'x'^2 + C'y'^2 + D'x' + E'y' + F = 0, with no x'y' term.
        final double theta = this.b == 0 ? 0 : Math.atan2(this.b, this.a - this.c) / 2;
        final double cos = Math.cos(theta);
        final double sin = Math.sin(theta);
        final double quadraticScale = Math.max(Math.abs(this.a), Math.max(Math.abs(this.b), Math.abs(this.c)));
        final double turnedA = zeroIfTiny(this.a * cos * cos + this.b * cos * sin + this.c * sin * sin, quadraticScale);
        final double turnedC = zeroIfTiny(this.a * sin * sin - this.b * cos * sin + this.c * cos * cos, quadraticScale);
        final double linearScale = Math.max(Math.abs(this.d), Math.abs(this.e));
        final double turnedD = zeroIfTiny(this.d * cos + this.e * sin, linearScale);
        final double turnedE = zeroIfTiny(this.e * cos - this.d * sin, linearScale);
        final Frame frame = new Frame(theta, cos, sin);
        if (turnedA == 0) {
            // C'(y' - k')^2 + D'x' + F' = 0: the x' and y' roles swap, and the axis turns by π/2 less.
            return parabolic(turnedC, turnedE, turnedD, frame, false);
        }
        if (turnedC == 0) {
            return parabolic(turnedA, turnedD, turnedE, frame, true);
        }
        return central(turnedA, turnedC, turnedD, turnedE, frame);
    }

    /**
     * The turned axes: x' along the angle θ and y' at right angles to it.
     */
    private record Frame(double theta, double cos, double sin) {

        /** {@return the point whose coordinates along the turned axes are (u, v)} */
        Point2D point(final double u, final double v) {
            return new Point2D(u * this.cos - v * this.sin, u * this.sin + v * this.cos);
        }
    }

    /**
     * {@return what A'(x' - h')^2 + C'(y' - k')^2 = G describes, where neither A' nor C' is 0}
     */
    private Analysis central(final double turnedA, final double turnedC, final double turnedD,
                             final double turnedE, final Frame frame) {
        final double h = -turnedD / (2 * turnedA);
        final double k = -turnedE / (2 * turnedC);
        final double fromD = turnedD * turnedD / (4 * turnedA);
        final double fromE = turnedE * turnedE / (4 * turnedC);
        final double g = zeroIfTiny(fromD + fromE - this.f,
                Math.max(Math.abs(this.f), Math.max(Math.abs(fromD), Math.abs(fromE))));
        final Point2D center = frame.point(h, k);
        final boolean sameSign = turnedA > 0 == turnedC > 0;
        if (g == 0) {
            return Analysis.of(sameSign ? ConicKind.POINT : ConicKind.INTERSECTING_LINES);
        }
        final double alongX = g / turnedA;
        final double alongY = g / turnedC;
        if (sameSign) {
            if (alongX < 0) {
                return Analysis.of(ConicKind.EMPTY);
            }
            if (Math.abs(turnedA - turnedC) <= ZERO * Math.max(Math.abs(turnedA), Math.abs(turnedC))) {
                return new Analysis(ConicKind.CIRCLE, new Circle(center, Math.sqrt(alongX)));
            }
            return new Analysis(ConicKind.ELLIPSE,
                    new Ellipse(center, Math.sqrt(alongX), Math.sqrt(alongY), frame.theta()));
        }
        if (alongX > 0) {
            return new Analysis(ConicKind.HYPERBOLA,
                    new Hyperbola(center, Math.sqrt(alongX), Math.sqrt(-alongY), frame.theta()));
        }
        return new Analysis(ConicKind.HYPERBOLA,
                new Hyperbola(center, Math.sqrt(alongY), Math.sqrt(-alongX), frame.theta() + PI / 2));
    }

    /**
     * {@return what S(s - s0)^2 + L·l + F' = 0 describes, where s is the squared coordinate along
     * the turned axes and l the other} When the squared coordinate is x', s = x' and l = y';
     * otherwise s = y' and l = x'.
     * @param square S, the coefficient of the squared coordinate; not 0
     * @param sameLinear the coefficient of the squared coordinate's own linear term
     * @param otherLinear L, the coefficient of the other coordinate's linear term
     * @param frame the turned axes
     * @param squaredIsX whether the squared coordinate is x'
     */
    private Analysis parabolic(final double square, final double sameLinear, final double otherLinear,
                               final Frame frame, final boolean squaredIsX) {
        final double s0 = -sameLinear / (2 * square);
        final double fromLinear = sameLinear * sameLinear / (4 * square);
        final double rest = zeroIfTiny(this.f - fromLinear, Math.max(Math.abs(this.f), Math.abs(fromLinear)));
        if (otherLinear == 0) {
            // S(s - s0)^2 = -F': two lines, one line or none.
            final double ratio = -rest / square;
            if (ratio == 0) {
                return Analysis.of(ConicKind.LINE);
            }
            return Analysis.of(ratio > 0 ? ConicKind.PARALLEL_LINES : ConicKind.EMPTY);
        }
        // (s - s0)^2 = 4p(l - l0), with 4p = -L/S and l0 = -F'/L.
        final double l0 = -rest / otherLinear;
        final double fourP = -otherLinear / square;
        final Point2D vertex = squaredIsX ? frame.point(s0, l0) : frame.point(l0, s0);
        // The parabola opens along +l when p > 0. The l axis is y' (θ + π/2) when s is x', and x' (θ) otherwise.
        final double axis = squaredIsX ? frame.theta() + PI / 2 : frame.theta();
        final double direction = fourP > 0 ? axis : axis + PI;
        return new Analysis(ConicKind.PARABOLA, new Parabola(vertex, Math.abs(fourP) / 4, direction));
    }

    private static double zeroIfTiny(final double value, final double scale) {
        return Math.abs(value) <= ZERO * scale ? 0 : value;
    }

    /**
     * {@return the equation as text, such as "x^2 + y^2 - 4x + 6y - 3 = 0"} Terms with a
     * coefficient of 0 are left out, a coefficient of 1 is not written, and numbers are written
     * as {@link Latex#plainNumber(double)} writes them.
     */
    @Override
    public String toString() {
        final StringBuilder text = new StringBuilder();
        term(text, this.a, "x^2");
        term(text, this.b, "xy");
        term(text, this.c, "y^2");
        term(text, this.d, "x");
        term(text, this.e, "y");
        term(text, this.f, "");
        return text + " = 0";
    }

    private static void term(final StringBuilder text, final double coefficient, final String variables) {
        if (coefficient == 0) {
            return;
        }
        final boolean first = text.length() == 0;
        if (coefficient < 0) {
            text.append(first ? "-" : " - ");
        } else if (!first) {
            text.append(" + ");
        }
        final double size = Math.abs(coefficient);
        final String number = Latex.plainNumber(size);
        if (variables.isEmpty()) {
            text.append(number);
        } else if (size != 1) {
            text.append(number.contains("/") ? "(" + number + ")" : number).append(variables);
        } else {
            text.append(variables);
        }
    }
}
