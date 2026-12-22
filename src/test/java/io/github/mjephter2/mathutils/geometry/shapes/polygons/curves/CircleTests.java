package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Circle;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ClosedCurve;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CircleTests {

    @Test
    public void circle_succeeds() {
        final ClosedCurve circle = new Circle(3);

        assertEquals(9 * Math.PI, circle.area(), 1e-12);
        assertEquals(6 * Math.PI, circle.perimeter(), 1e-12);
    }

    // Area and perimeter of the unit circle are π and 2π to full double precision.
    @Test
    public void unitCircle_fullPrecision() {
        final ClosedCurve circle = new Circle(1);

        assertEquals(Math.PI, circle.area());
        assertEquals(2 * Math.PI, circle.perimeter());
    }

    // A radius small enough that two-decimal values would be 0 still gives non-zero results.
    @Test
    public void smallRadius_notRoundedToZero() {
        final ClosedCurve circle = new Circle(0.01);

        assertEquals(Math.PI * 0.0001, circle.area(), 1e-18);
        assertEquals(Math.PI * 0.02, circle.perimeter(), 1e-15);
    }

    // A circle made from its radius alone is centered at the origin.
    @Test
    public void radiusOnly_centeredAtOrigin() {
        final Circle circle = new Circle(2);

        assertEquals(Point2D.ORIGIN, circle.center());
        assertEquals(2, circle.radius());
        assertEquals(new Circle(Point2D.ORIGIN, 2), circle);
    }

    // The center, radius and diameter are kept as given.
    @Test
    public void centerRadiusDiameter() {
        final Circle circle = new Circle(new Point2D(1, -2), 3);

        assertEquals(new Point2D(1, -2), circle.center());
        assertEquals(3, circle.radius());
        assertEquals(6, circle.diameter());
    }

    // Area and perimeter depend only on the radius, not on the center.
    @Test
    public void areaAndPerimeter_ignoreCenter() {
        final Circle moved = new Circle(new Point2D(100, -50), 3);

        assertEquals(new Circle(3).area(), moved.area());
        assertEquals(new Circle(3).perimeter(), moved.perimeter());
    }

    // Zero, negative, NaN and infinite radii are rejected by both constructors.
    @ParameterizedTest
    @ValueSource(doubles = {0, -0.0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidRadius_rejected(final double radius) {
        assertThrows(IllegalArgumentException.class, () -> new Circle(radius));
        assertThrows(IllegalArgumentException.class, () -> new Circle(new Point2D(1, 1), radius));
    }

    // A null center is rejected.
    @Test
    public void nullCenter_rejected() {
        assertThrows(NullPointerException.class, () -> new Circle(null, 1));
    }

    // Points inside the circle and on it are contained; points outside are not.
    @Test
    public void contains() {
        final Circle circle = new Circle(new Point2D(1, 1), 2);

        assertTrue(circle.contains(new Point2D(1, 1)));
        assertTrue(circle.contains(new Point2D(2, 2)));
        assertTrue(circle.contains(new Point2D(3, 1)));
        assertTrue(circle.contains(new Point2D(1, -1)));
        assertFalse(circle.contains(new Point2D(3.01, 1)));
        assertFalse(circle.contains(new Point2D(3, 3)));
    }

    // Only points at the radius's distance from the center are on the circle.
    @Test
    public void isOnCircle() {
        final Circle circle = new Circle(new Point2D(1, 1), 5);

        assertTrue(circle.isOnCircle(new Point2D(4, 5)));
        assertTrue(circle.isOnCircle(new Point2D(-4, 1)));
        assertFalse(circle.isOnCircle(new Point2D(1, 1)));
        assertFalse(circle.isOnCircle(new Point2D(4, 5.001)));
    }

    // A point computed from the circle, with rounding error in its last digits, still counts as on it.
    @Test
    public void isOnCircle_toleratesRounding() {
        final Circle circle = new Circle(new Point2D(0.1, 0.2), 0.3);

        for (int i = 0; i < 360; i++) {
            final Point2D point = circle.pointAt(Math.toRadians(i));
            assertTrue(circle.isOnCircle(point), "angle " + i);
            assertTrue(circle.contains(point), "angle " + i);
        }
    }

    // The tolerance grows with the radius, so points on a huge circle still count as on it.
    @Test
    public void isOnCircle_largeRadius() {
        final Circle circle = new Circle(1e12);

        assertTrue(circle.isOnCircle(circle.pointAt(1)));
        assertFalse(circle.isOnCircle(new Point2D(1e12 + 1e4, 0)));
    }

    // Containment checks reject a null point.
    @Test
    public void nullPoint_rejected() {
        final Circle circle = new Circle(1);

        assertThrows(NullPointerException.class, () -> circle.contains(null));
        assertThrows(NullPointerException.class, () -> circle.isOnCircle(null));
    }

    // The point at an angle is measured counterclockwise from the positive x-axis.
    @Test
    public void pointAt() {
        final Circle circle = new Circle(new Point2D(1, 2), 3);

        assertPoint(4, 2, circle.pointAt(0));
        assertPoint(1, 5, circle.pointAt(Math.PI / 2));
        assertPoint(-2, 2, circle.pointAt(Math.PI));
        assertPoint(1, -1, circle.pointAt(-Math.PI / 2));
        assertPoint(4, 2, circle.pointAt(2 * Math.PI));
    }

    // NaN and infinite angles are rejected.
    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void pointAt_nonFiniteAngle_rejected(final double angle) {
        assertThrows(IllegalArgumentException.class, () -> new Circle(1).pointAt(angle));
    }

    // Circles are equal when their centers and radii are; equal circles hash alike.
    @Test
    public void equalsAndHashCode() {
        final Circle circle = new Circle(new Point2D(1, 2), 3);
        final Circle same = new Circle(new Point2D(1, 2), 3);

        assertEquals(circle, same);
        assertEquals(circle.hashCode(), same.hashCode());
        assertEquals(circle, circle);
        assertNotEquals(circle, new Circle(new Point2D(1, 2), 4));
        assertNotEquals(circle, new Circle(new Point2D(2, 1), 3));
        assertNotEquals(circle, null);
        assertNotEquals(circle, "(x - 1)^2 + (y - 2)^2 = 9");
    }

    // A circle at the origin prints as x^2 + y^2 = r^2.
    @Test
    public void toString_atOrigin() {
        assertEquals("x^2 + y^2 = 4", new Circle(2).toString());
    }

    // The shifts print with the opposite sign of the center's coordinates.
    @Test
    public void toString_shifted() {
        assertEquals("(x - 1)^2 + (y + 2)^2 = 9", new Circle(new Point2D(1, -2), 3).toString());
        assertEquals("(x + 0.5)^2 + y^2 = 0.25", new Circle(new Point2D(-0.5, 0), 0.5).toString());
        assertEquals("x^2 + (y - 3)^2 = 1", new Circle(new Point2D(0, 3), 1).toString());
    }

    // When r^2 is a long decimal, the radius is printed squared instead, unless r^2 is a simple fraction.
    @Test
    public void toString_longSquare() {
        assertEquals("x^2 + y^2 = 3.141592653589793^2", new Circle(Math.PI).toString());
        assertEquals("x^2 + y^2 = 2", new Circle(Math.sqrt(2)).toString());
        assertEquals("x^2 + y^2 = 0.01", new Circle(0.1).toString());
        assertEquals("x^2 + y^2 = 1/3", new Circle(Math.sqrt(1.0 / 3)).toString());
    }

    // When r^2 is too large for a double, the radius is printed squared instead.
    @Test
    public void toString_hugeRadius() {
        assertEquals("x^2 + y^2 = " + new java.math.BigDecimal("1e200").toPlainString() + "^2",
                new Circle(1e200).toString());
    }

    private static void assertPoint(final double x, final double y, final Point2D actual) {
        assertEquals(x, actual.x(), 1e-12);
        assertEquals(y, actual.y(), 1e-12);
    }
}
