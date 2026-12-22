package io.github.mjephter2.mathutils.geometry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class Point2DTests {

    // The coordinates are kept as given.
    @Test
    public void coordinates() {
        final Point2D point = new Point2D(1.5, -2);

        assertEquals(1.5, point.x());
        assertEquals(-2, point.y());
    }

    // The origin is (0, 0).
    @Test
    public void origin() {
        assertEquals(new Point2D(0, 0), Point2D.ORIGIN);
    }

    // NaN and infinite coordinates are rejected, in either place.
    @Test
    public void nonFiniteCoordinates_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new Point2D(Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> new Point2D(0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Point2D(Double.POSITIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> new Point2D(0, Double.NEGATIVE_INFINITY));
    }

    // -0.0 is stored as 0.0, so the points are equal, hash alike and print without a minus sign.
    @Test
    public void negativeZero_sameAsZero() {
        final Point2D point = new Point2D(-0.0, -0.0);

        assertEquals(Point2D.ORIGIN, point);
        assertEquals(Point2D.ORIGIN.hashCode(), point.hashCode());
        assertEquals("(0, 0)", point.toString());
    }

    // Points with different coordinates are not equal.
    @Test
    public void differentPoints_notEqual() {
        assertNotEquals(new Point2D(1, 2), new Point2D(2, 1));
    }

    // The distance is the length of the segment between the points, in both directions.
    @Test
    public void distanceTo() {
        final Point2D a = new Point2D(1, 2);
        final Point2D b = new Point2D(4, 6);

        assertEquals(5, a.distanceTo(b));
        assertEquals(5, b.distanceTo(a));
        assertEquals(0, a.distanceTo(a));
    }

    // The distance does not overflow when the squares of the differences would.
    @Test
    public void distanceTo_largeCoordinates() {
        final Point2D a = new Point2D(-3e200, 0);
        final Point2D b = new Point2D(0, 4e200);

        assertEquals(5e200, a.distanceTo(b), 1e188);
    }

    // The distance to a null point is rejected.
    @Test
    public void distanceTo_null_rejected() {
        assertThrows(NullPointerException.class, () -> Point2D.ORIGIN.distanceTo(null));
    }

    // Translating moves the point by the given amounts.
    @Test
    public void translate() {
        assertEquals(new Point2D(4, -1), new Point2D(1, 2).translate(3, -3));
    }

    // Translating past the largest double is rejected.
    @Test
    public void translate_overflow_rejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Point2D(Double.MAX_VALUE, 0).translate(Double.MAX_VALUE, 0));
    }

    // The text form writes whole numbers without ".0" and keeps decimals and signs.
    @Test
    public void toString_format() {
        assertEquals("(1, -2.5)", new Point2D(1, -2.5).toString());
        assertEquals("(0.1, 3)", new Point2D(0.1, 3.0).toString());
    }

    // A long decimal that stands for a simple fraction prints as the fraction.
    @Test
    public void toString_fraction() {
        assertEquals("(1/3, 0)", new Point2D(1.0 / 3, 0).toString());
    }
}
