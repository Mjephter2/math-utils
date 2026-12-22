package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.PolarPoint;
import io.github.mjephter2.mathutils.geometry.shapes.curves.PolarCurve;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class PolarCurveTests {

    private static final double TOLERANCE = 1e-9;
    private static final double TURN = 2 * Math.PI;

    private static PolarCurve curve(final String radius) {
        return new PolarCurve(Functions.parseUnivariate(radius));
    }

    // The function is required.
    @Test
    public void nullRadius() {
        assertThrows(NullPointerException.class, () -> new PolarCurve(null));
    }

    // A point of the curve is (f(θ), θ), or (f(θ) cos θ, f(θ) sin θ) in x and y.
    @Test
    public void points() {
        final PolarCurve rose = curve("2*sin(3t)");
        assertEquals(new PolarPoint(2 * Math.sin(Math.PI / 2), Math.PI / 6), rose.polarPointAt(Math.PI / 6));
        final Point2D point = rose.pointAt(Math.PI / 6);
        assertEquals(Math.sqrt(3), point.x(), TOLERANCE);
        assertEquals(1, point.y(), TOLERANCE);
        final Point2D behind = curve("t - 2").pointAt(0);
        assertEquals(-2, behind.x(), TOLERANCE);
        assertEquals(0, behind.y(), TOLERANCE);
    }

    // An angle where the function is not finite has no point.
    @Test
    public void undefinedPoint() {
        assertThrows(IllegalArgumentException.class, () -> curve("1/t").pointAt(0));
        assertThrows(IllegalArgumentException.class, () -> curve("t").pointAt(Double.NaN));
    }

    // r = 2 is the circle of radius 2: area 4π and length 4π over one turn.
    @Test
    public void circle() {
        final PolarCurve circle = curve("2");
        assertEquals(4 * Math.PI, circle.area(0, TURN), TOLERANCE);
        assertEquals(4 * Math.PI, circle.arcLength(0, TURN), TOLERANCE);
        assertEquals(Math.PI, circle.area(0, Math.PI / 2), TOLERANCE);
    }

    // The cardioid r = 1 + cos θ has area 3π/2 and length 8.
    @Test
    public void cardioid() {
        final PolarCurve cardioid = curve("1 + cos(t)");
        assertEquals(1.5 * Math.PI, cardioid.area(0, TURN), TOLERANCE);
        assertEquals(8, cardioid.arcLength(0, TURN), TOLERANCE);
    }

    // The angle can be written θ or theta, and π can be written as a symbol.
    @Test
    public void writtenWithTheta() {
        assertEquals(1.5 * Math.PI, curve("1 + cos(\u03b8)").area(0, TURN), TOLERANCE);
        assertEquals(1.5 * Math.PI, curve("1 + cos(theta)").area(0, TURN), TOLERANCE);
        assertEquals(Math.PI, curve("2sin(3\u03b8)").area(0, Math.PI), TOLERANCE);
        assertEquals(2, curve("\u03b8/\u03c0").pointAt(2 * Math.PI).x(), TOLERANCE);
    }

    // The rose r = 2 sin 3θ traces its three petals once over [0, π], with area π.
    @Test
    public void rose() {
        final PolarCurve rose = curve("2*sin(3t)");
        assertEquals(Math.PI, rose.area(0, Math.PI), TOLERANCE);
        assertEquals(2 * Math.PI, rose.area(0, TURN), TOLERANCE);
    }

    // The spiral r = θ has the length (θ/2)√(θ² + 1) + ½ ln(θ + √(θ² + 1)) from 0.
    @Test
    public void spiral() {
        final PolarCurve spiral = curve("t");
        for (final double end : new double[] {1, TURN, 10 * TURN}) {
            final double root = Math.sqrt(end * end + 1);
            assertEquals(end / 2 * root + Math.log(end + root) / 2, spiral.arcLength(0, end), 1e-9 * end * end);
            assertEquals(end * end * end / 6, spiral.area(0, end), 1e-9 * end * end * end);
        }
    }

    // Reversed angles give the negated area and length, and equal angles give 0.
    @Test
    public void reversed() {
        final PolarCurve cardioid = curve("1 + cos(t)");
        assertEquals(-cardioid.area(0, 1), cardioid.area(1, 0), TOLERANCE);
        assertEquals(-cardioid.arcLength(0, 1), cardioid.arcLength(1, 0), TOLERANCE);
        assertEquals(0, cardioid.area(2, 2));
    }

    // Angles must be finite, and the function must be finite between them.
    @Test
    public void invalidRanges() {
        final PolarCurve cardioid = curve("1 + cos(t)");
        assertThrows(IllegalArgumentException.class, () -> cardioid.area(0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> cardioid.arcLength(Double.NaN, 1));
        assertThrows(ArithmeticException.class, () -> curve("1/t").area(-1, 1));
    }

    // A very large curve is measured as quickly as a small one, and as accurately relative to its size.
    @Test
    public void largeCurvesAreMeasuredQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final PolarCurve large = curve("1000000t^3");
            final double area = large.area(0, 2 * Math.PI);
            final double exactArea = 1e12 * Math.pow(2 * Math.PI, 7) / 14;
            assertEquals(exactArea, area, 1e-12 * exactArea);
            // the length of r = c t^3 is c times the length of r = t^3
            final double length = large.arcLength(0, 2 * Math.PI);
            final double small = curve("t^3").arcLength(0, 2 * Math.PI);
            assertEquals(1e6 * small, length, 1e-12 * length);
        });
    }
}
