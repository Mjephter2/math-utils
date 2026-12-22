package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Circle;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Conic;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicEquation;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicKind;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Ellipse;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Hyperbola;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Parabola;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ConicEquationTests {

    // The coefficients are kept as given, and -0.0 is stored as 0.0.
    @Test
    public void coefficients() {
        final ConicEquation equation = new ConicEquation(1, 2, 3, 4, 5, 6);

        assertEquals(1, equation.a());
        assertEquals(2, equation.b());
        assertEquals(3, equation.c());
        assertEquals(4, equation.d());
        assertEquals(5, equation.e());
        assertEquals(6, equation.f());
        assertEquals(new ConicEquation(1, 0, 0, 0, 0, 0), new ConicEquation(1, -0.0, -0.0, -0.0, -0.0, -0.0));
    }

    // NaN and infinite coefficients are rejected in every place.
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    public void nonFiniteCoefficient_rejected(final int place) {
        for (final double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            final double[] coefficients = {1, 1, 1, 1, 1, 1};
            coefficients[place] = bad;
            assertThrows(IllegalArgumentException.class, () -> of(coefficients));
        }
    }

    // An equation with no x^2, xy or y^2 term is not a conic.
    @Test
    public void noSquareTerm_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new ConicEquation(0, 0, 0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ConicEquation(-0.0, 0, -0.0, 1, 1, 1));
    }

    // The discriminant is B^2 - 4AC.
    @Test
    public void discriminant() {
        assertEquals(-4, new ConicEquation(1, 0, 1, 0, 0, -1).discriminant());
        assertEquals(0, new ConicEquation(1, 2, 1, 0, 0, 0).discriminant());
        assertEquals(4, new ConicEquation(1, 0, -1, 0, 0, -1).discriminant());
        assertEquals(1, new ConicEquation(0, 1, 0, 0, 0, -1).discriminant());
    }

    // The value at a point is the left side of the equation there.
    @Test
    public void valueAt() {
        final ConicEquation equation = new ConicEquation(1, 2, 3, 4, 5, 6);

        assertEquals(1 * 4 + 2 * 2 * -1 + 3 * 1 + 4 * 2 + 5 * -1 + 6, equation.valueAt(new Point2D(2, -1)));
        assertEquals(6, equation.valueAt(Point2D.ORIGIN));
        assertThrows(NullPointerException.class, () -> equation.valueAt(null));
    }

    // Completing the squares finds the circle's center and radius.
    @Test
    public void circle() {
        final ConicEquation equation = new ConicEquation(1, 0, 1, -4, 6, -3);

        assertEquals(ConicKind.CIRCLE, equation.kind());
        assertEquals(new Circle(new Point2D(2, -3), 4), equation.shape().orElseThrow());
    }

    // A common factor makes no difference, even a negative one.
    @Test
    public void circle_scaled() {
        assertEquals(new Circle(new Point2D(2, -3), 4), new ConicEquation(-3, 0, -3, 12, -18, 9).shape().orElseThrow());
    }

    // An ellipse along the axes keeps its semi-axes in order, x first.
    @Test
    public void ellipse_axisAligned() {
        final ConicEquation equation = new ConicEquation(9, 0, 4, -18, 16, -11);

        assertEquals(ConicKind.ELLIPSE, equation.kind());
        assertEquals(new Ellipse(new Point2D(1, -2), 2, 3), equation.shape().orElseThrow());
    }

    // An xy term turns the ellipse: 5x^2 + 4xy + 2y^2 = 6 has semi-axes 1 and √6.
    @Test
    public void ellipse_turned() {
        final Ellipse ellipse = (Ellipse) new ConicEquation(5, 4, 2, 0, 0, -6).shape().orElseThrow();

        assertPoint(0, 0, ellipse.center());
        assertEquals(1, ellipse.a(), 1e-12);
        assertEquals(Math.sqrt(6), ellipse.b(), 1e-12);
        assertEquals(Math.atan2(4, 3) / 2, ellipse.rotation(), 1e-12);
    }

    // An xy term with equal squares can still be a circle, here once rounding is set aside.
    @Test
    public void circle_fromTurnedForm() {
        final double tiny = 1e-15;
        final Conic shape = new ConicEquation(1, tiny, 1, 0, 0, -4).shape().orElseThrow();

        assertInstanceOf(Circle.class, shape);
        assertEquals(2, ((Circle) shape).radius(), 1e-12);
    }

    // Parabolas opening up, down, right and left come out with their vertex and focal length.
    @ParameterizedTest
    @CsvSource({
            // a, c, d, e, f, vertex x, vertex y, focal length, direction / π
            "1, 0, 0, -1, 0, 0, 0, 0.25, 0.5",
            "1, 0, -2, 8, 9, 1, -1, 2, 1.5",
            "0, 1, -1, 0, 0, 0, 0, 0.25, 0",
            "0, -2, 4, 8, 1, -2.25, 2, 0.5, 0",
            "0, 1, 4, -2, 9, -2, 1, 1, 1"
    })
    public void parabola_axisAligned(final double a, final double c, final double d, final double e, final double f,
                                     final double vx, final double vy, final double focal, final double direction) {
        final ConicEquation equation = new ConicEquation(a, 0, c, d, e, f);

        assertEquals(ConicKind.PARABOLA, equation.kind());
        final Parabola parabola = (Parabola) equation.shape().orElseThrow();
        assertPoint(vx, vy, parabola.vertex());
        assertEquals(focal, parabola.focalLength(), 1e-12);
        assertEquals(direction * Math.PI, parabola.direction(), 1e-12);
    }

    // A parabola whose axis is turned: x^2 + 2xy + y^2 + x - y = 0 opens toward 3π/4.
    @Test
    public void parabola_turned() {
        final Parabola parabola = (Parabola) new ConicEquation(1, 2, 1, 1, -1, 0).shape().orElseThrow();

        assertPoint(0, 0, parabola.vertex());
        assertEquals(Math.sqrt(2) / 8, parabola.focalLength(), 1e-12);
        assertEquals(3 * Math.PI / 4, parabola.direction(), 1e-12);
    }

    // Hyperbolas opening left and right, or up and down, come out with their axes.
    @Test
    public void hyperbola_axisAligned() {
        assertEquals(new Hyperbola(new Point2D(1, -2), 3, 4),
                new ConicEquation(16, 0, -9, -32, -36, -164).shape().orElseThrow());
        final Hyperbola vertical = (Hyperbola) new ConicEquation(-1, 0, 4, 0, 0, -4).shape().orElseThrow();
        assertEquals(Math.PI / 2, vertical.rotation(), 1e-15);
        assertEquals(1, vertical.a(), 1e-15);
        assertEquals(2, vertical.b(), 1e-15);
    }

    // xy = 1 is a hyperbola turned by π/4 with both semi-axes √2.
    @Test
    public void hyperbola_xy() {
        final ConicEquation equation = new ConicEquation(0, 1, 0, 0, 0, -1);
        final Hyperbola hyperbola = (Hyperbola) equation.shape().orElseThrow();

        assertEquals(ConicKind.HYPERBOLA, equation.kind());
        assertEquals(Math.PI / 4, hyperbola.rotation(), 1e-15);
        assertEquals(Math.sqrt(2), hyperbola.a(), 1e-12);
        assertEquals(Math.sqrt(2), hyperbola.b(), 1e-12);
    }

    // Degenerate equations are recognized and have no shape.
    @ParameterizedTest
    @CsvSource({
            "1, 0, 1, 0, 0, 0, POINT",
            "1, 0, 1, -2, -4, 5, POINT",
            "1, 0, 1, 0, 0, 1, EMPTY",
            "1, 0, -1, 0, 0, 0, INTERSECTING_LINES",
            "0, 1, 0, 0, 0, 0, INTERSECTING_LINES",
            "1, -2, 1, 0, 0, 0, LINE",
            "1, 0, 0, -2, 0, 1, LINE",
            "1, 0, 0, 0, 0, -1, PARALLEL_LINES",
            "0, 0, 1, 0, 0, -4, PARALLEL_LINES",
            "1, 0, 0, 0, 0, 1, EMPTY",
            "1, 2, 1, 0, 0, 1, EMPTY"
    })
    public void degenerate(final double a, final double b, final double c, final double d, final double e,
                           final double f, final ConicKind kind) {
        final ConicEquation equation = new ConicEquation(a, b, c, d, e, f);

        assertEquals(kind, equation.kind());
        assertTrue(kind.isDegenerate());
        assertTrue(equation.shape().isEmpty());
    }

    // The four conic sections are not degenerate.
    @Test
    public void kinds_notDegenerate() {
        for (final ConicKind kind : List.of(ConicKind.CIRCLE, ConicKind.ELLIPSE, ConicKind.PARABOLA,
                ConicKind.HYPERBOLA)) {
            assertFalse(kind.isDegenerate(), kind.name());
        }
    }

    // Every point of the shape found satisfies the equation, for many random equations of every kind.
    @Test
    public void shapePoints_satisfyEquation() {
        final Random random = new Random(42);
        int checked = 0;
        for (int i = 0; i < 2000; i++) {
            final double a = coefficient(random);
            final double b = coefficient(random);
            final double c = coefficient(random);
            if (a == 0 && b == 0 && c == 0) {
                continue;
            }
            final ConicEquation equation = new ConicEquation(a, b, c, coefficient(random), coefficient(random),
                    coefficient(random));
            final Conic shape = equation.shape().orElse(null);
            if (shape == null) {
                continue;
            }
            for (final Point2D point : samples(shape)) {
                final double scale = scale(equation, point);
                assertEquals(0, equation.valueAt(point), 1e-9 * scale, equation + " at " + point);
            }
            checked++;
        }
        assertTrue(checked > 1000);
    }

    // Shapes built from the classes and written in general form are found again.
    @Test
    public void roundTrip_parabolaFromVertexForm() {
        // y = 2(x - 3)^2 + 1, so 2x^2 - 12x - y + 19 = 0.
        assertEquals(Parabola.vertical(new Point2D(3, 1), 0.125), new ConicEquation(2, 0, 0, -12, -1, 19).shape().orElseThrow());
    }

    // The text form leaves out zero terms and coefficients of 1, and keeps signs.
    @Test
    public void toString_format() {
        assertEquals("x^2 + y^2 - 4x + 6y - 3 = 0", new ConicEquation(1, 0, 1, -4, 6, -3).toString());
        assertEquals("-x^2 + xy - 2.5y^2 = 0", new ConicEquation(-1, 1, -2.5, 0, 0, 0).toString());
        assertEquals("xy - 1 = 0", new ConicEquation(0, 1, 0, 0, 0, -1).toString());
        assertEquals("3x^2 - y = 0", new ConicEquation(3, 0, 0, 0, -1, 0).toString());
        assertEquals("(1/3)y^2 + (2/3)x + 1/3 = 0", new ConicEquation(0, 0, 1.0 / 3, 2.0 / 3, 0, 1.0 / 3).toString());
    }

    private static ConicEquation of(final double[] coefficients) {
        return new ConicEquation(coefficients[0], coefficients[1], coefficients[2], coefficients[3],
                coefficients[4], coefficients[5]);
    }

    // Small whole numbers, with zero often, so that parabolas and degenerate cases come up.
    private static double coefficient(final Random random) {
        return random.nextInt(3) == 0 ? 0 : random.nextInt(11) - 5;
    }

    private static List<Point2D> samples(final Conic shape) {
        final List<Point2D> points = new ArrayList<>();
        for (int i = -10; i <= 10; i++) {
            final double t = i * 0.3;
            if (shape instanceof Circle circle) {
                points.add(circle.pointAt(t));
            } else if (shape instanceof Ellipse ellipse) {
                points.add(ellipse.pointAt(t));
            } else if (shape instanceof Parabola parabola) {
                points.add(parabola.pointAt(t));
            } else if (shape instanceof Hyperbola hyperbola) {
                points.add(hyperbola.pointAt(t));
                points.add(hyperbola.otherBranchPointAt(t));
            }
        }
        return points;
    }

    // The sizes of the terms added up at the point, so the tolerance follows the numbers involved.
    private static double scale(final ConicEquation equation, final Point2D point) {
        final double x = Math.abs(point.x());
        final double y = Math.abs(point.y());
        return 1 + Math.abs(equation.a()) * x * x + Math.abs(equation.b()) * x * y + Math.abs(equation.c()) * y * y
                + Math.abs(equation.d()) * x + Math.abs(equation.e()) * y + Math.abs(equation.f());
    }

    private static void assertPoint(final double x, final double y, final Point2D actual) {
        assertEquals(x, actual.x(), 1e-12);
        assertEquals(y, actual.y(), 1e-12);
    }
}
