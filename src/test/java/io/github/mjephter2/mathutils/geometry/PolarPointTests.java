package io.github.mjephter2.mathutils.geometry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PolarPointTests {

    private static final double TOLERANCE = 1e-12;

    private static void assertClose(final Point2D expected, final Point2D actual) {
        assertEquals(expected.x(), actual.x(), TOLERANCE, actual.toString());
        assertEquals(expected.y(), actual.y(), TOLERANCE, actual.toString());
    }

    // The coordinates are kept as given, and -0.0 is stored as 0.0.
    @Test
    public void coordinates() {
        final PolarPoint point = new PolarPoint(-0.0, -0.0);
        assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(point.r()));
        assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(point.theta()));
        assertEquals(-2, new PolarPoint(-2, 7).r());
        assertEquals(7, new PolarPoint(-2, 7).theta());
    }

    // Coordinates must be finite.
    @ParameterizedTest
    @CsvSource({"NaN, 0", "0, NaN", "Infinity, 0", "0, -Infinity"})
    public void invalid(final double r, final double theta) {
        assertThrows(IllegalArgumentException.class, () -> new PolarPoint(r, theta));
    }

    // (r, θ) is (r cos θ, r sin θ) in x and y.
    @Test
    public void toPoint2D() {
        assertClose(new Point2D(2, 0), new PolarPoint(2, 0).toPoint2D());
        assertClose(new Point2D(0, 3), new PolarPoint(3, Math.PI / 2).toPoint2D());
        assertClose(new Point2D(-1, -1), new PolarPoint(Math.sqrt(2), 5 * Math.PI / 4).toPoint2D());
        assertClose(new Point2D(-2, 0), new PolarPoint(2, Math.PI).toPoint2D());
        assertClose(new Point2D(-2, 0), new PolarPoint(-2, 0).toPoint2D());
    }

    // A point in x and y gets r ≥ 0 and θ in [0, 2π).
    @Test
    public void of() {
        assertEquals(new PolarPoint(0, 0), PolarPoint.of(Point2D.ORIGIN));
        assertEquals(new PolarPoint(5, Math.atan2(4, 3)), PolarPoint.of(new Point2D(3, 4)));
        assertEquals(new PolarPoint(1, Math.PI), PolarPoint.of(new Point2D(-1, 0)));
        assertEquals(new PolarPoint(1, 3 * Math.PI / 2), PolarPoint.of(new Point2D(0, -1)));
        assertEquals(0, PolarPoint.of(new Point2D(1, -1e-300)).theta(), TOLERANCE);
    }

    // Normalizing keeps the point and moves r and θ into r ≥ 0 and θ in [0, 2π).
    @Test
    public void normalized() {
        assertEquals(new PolarPoint(0, 0), new PolarPoint(0, 5).normalized());
        assertEquals(2, new PolarPoint(2, 1 + 4 * Math.PI).normalized().r());
        assertEquals(1, new PolarPoint(2, 1 + 4 * Math.PI).normalized().theta(), TOLERANCE);
        assertEquals(new PolarPoint(2, Math.PI), new PolarPoint(-2, 0).normalized());
        assertEquals(3 * Math.PI / 2, new PolarPoint(1, -Math.PI / 2).normalized().theta(), TOLERANCE);
        assertEquals(0, new PolarPoint(1, -1e-20).normalized().theta());
        assertEquals(0, new PolarPoint(1, 2 * Math.PI).normalized().theta());
    }

    // Going to x and y and back gives the same point, for random and very large points.
    @Test
    public void roundTrip() {
        final Random random = new Random(3);
        for (int i = 0; i < 10_000; i++) {
            final Point2D point = new Point2D(random.nextDouble() * 200 - 100, random.nextDouble() * 200 - 100);
            final PolarPoint polar = PolarPoint.of(point);
            assertTrue(polar.r() >= 0 && polar.theta() >= 0 && polar.theta() < 2 * Math.PI, polar.toString());
            final Point2D back = polar.toPoint2D();
            assertEquals(point.x(), back.x(), 1e-12 * 100);
            assertEquals(point.y(), back.y(), 1e-12 * 100);
            final PolarPoint turned = new PolarPoint(-polar.r(), polar.theta() + 7 * Math.PI);
            assertClose(polar.toPoint2D(), turned.toPoint2D());
            assertEquals(polar.theta(), turned.normalized().theta(), 1e-12);
        }
        final Point2D far = new Point2D(1e300, -1e300);
        assertEquals(Math.sqrt(2) * 1e300, PolarPoint.of(far).r(), 1e286);
        assertEquals(7 * Math.PI / 4, PolarPoint.of(far).theta(), TOLERANCE);
    }

    // The text writes both numbers plainly.
    @Test
    public void text() {
        assertEquals("(2, 0.5)", new PolarPoint(2, 0.5).toString());
        assertEquals("(-1, 3)", new PolarPoint(-1, 3).toString());
    }
}
