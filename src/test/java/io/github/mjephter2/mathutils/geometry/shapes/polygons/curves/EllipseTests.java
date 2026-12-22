package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Circle;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Ellipse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EllipseTests {

    private static final Point2D CENTER = new Point2D(1, -2);

    // The center, semi-axes and angle are kept as given.
    @Test
    public void accessors() {
        final Ellipse ellipse = new Ellipse(CENTER, 3, 2, 0.5);

        assertEquals(CENTER, ellipse.center());
        assertEquals(3, ellipse.a());
        assertEquals(2, ellipse.b());
        assertEquals(0.5, ellipse.rotation());
    }

    // The three-argument constructor makes an ellipse that is not turned.
    @Test
    public void notTurned() {
        assertEquals(new Ellipse(CENTER, 3, 2, 0), new Ellipse(CENTER, 3, 2));
        assertEquals(0, new Ellipse(CENTER, 3, 2).rotation());
    }

    // Zero, negative, NaN and infinite semi-axes are rejected, in either place.
    @ParameterizedTest
    @ValueSource(doubles = {0, -0.0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidSemiAxis_rejected(final double length) {
        assertThrows(IllegalArgumentException.class, () -> new Ellipse(CENTER, length, 1));
        assertThrows(IllegalArgumentException.class, () -> new Ellipse(CENTER, 1, length));
    }

    // NaN and infinite angles are rejected.
    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidRotation_rejected(final double rotation) {
        assertThrows(IllegalArgumentException.class, () -> new Ellipse(CENTER, 3, 2, rotation));
    }

    // A null center is rejected.
    @Test
    public void nullCenter_rejected() {
        assertThrows(NullPointerException.class, () -> new Ellipse(null, 3, 2));
    }

    // The angle is kept in [0, π): turning by π more or less gives the same ellipse.
    @Test
    public void rotation_normalized() {
        assertEquals(0.5, new Ellipse(CENTER, 3, 2, 0.5 + Math.PI).rotation(), 1e-15);
        assertEquals(0.5, new Ellipse(CENTER, 3, 2, 0.5 - Math.PI).rotation(), 1e-15);
        assertEquals(Math.PI - 0.5, new Ellipse(CENTER, 3, 2, -0.5).rotation(), 1e-15);
        assertEquals(0, new Ellipse(CENTER, 3, 2, Math.PI).rotation());
        assertEquals(0, new Ellipse(CENTER, 3, 2, -Math.PI).rotation());
        assertEquals(0, new Ellipse(CENTER, 3, 2, 10 * Math.PI).rotation(), 1e-14);
    }

    // A tiny negative angle, which rounds to π once π is added, is stored as 0.
    @Test
    public void rotation_tinyNegative_isZero() {
        assertEquals(0, new Ellipse(CENTER, 3, 2, -1e-20).rotation());
    }

    // -0.0 is stored as 0.0, so the ellipses are equal.
    @Test
    public void rotation_negativeZero() {
        assertEquals(new Ellipse(CENTER, 3, 2, 0), new Ellipse(CENTER, 3, 2, -0.0));
    }

    // A circle's angle is always 0, as turning a circle changes nothing.
    @Test
    public void circle_rotationIgnored() {
        final Ellipse turned = new Ellipse(CENTER, 2, 2, 1.2);

        assertEquals(0, turned.rotation());
        assertEquals(new Ellipse(CENTER, 2, 2), turned);
        assertTrue(turned.isCircle());
        assertFalse(new Ellipse(CENTER, 2, 3).isCircle());
    }

    // The major and minor semi-axes are the longer and shorter of a and b, in either order.
    @Test
    public void majorAndMinor() {
        assertEquals(3, new Ellipse(CENTER, 3, 2).semiMajorAxis());
        assertEquals(2, new Ellipse(CENTER, 3, 2).semiMinorAxis());
        assertEquals(3, new Ellipse(CENTER, 2, 3).semiMajorAxis());
        assertEquals(2, new Ellipse(CENTER, 2, 3).semiMinorAxis());
    }

    // The area is π·a·b.
    @Test
    public void area() {
        assertEquals(6 * Math.PI, new Ellipse(CENTER, 3, 2).area(), 1e-12);
        assertEquals(Math.PI, new Ellipse(CENTER, 1, 1).area());
    }

    // The perimeter matches known values of the complete elliptic integral to 12 or more digits.
    @ParameterizedTest
    @CsvSource({
            "3, 2, 15.865439589290589",
            "2, 3, 15.865439589290589",
            "5, 1, 21.010044539689",
            "10, 5, 48.442241102738",
            "1, 1, 6.283185307179586"
    })
    public void perimeter_knownValues(final double a, final double b, final double expected) {
        assertEquals(expected, new Ellipse(CENTER, a, b).perimeter(), 1e-11);
    }

    // The perimeter of a circle is exactly 2πr, as Circle gives it.
    @Test
    public void perimeter_circle() {
        assertEquals(new Circle(2.5).perimeter(), new Ellipse(CENTER, 2.5, 2.5).perimeter(), 1e-15);
    }

    // The perimeter matches the arc length found by adding up many small pieces of the curve.
    @ParameterizedTest
    @CsvSource({"3, 2", "7, 0.3", "1, 40", "1, 0.999999", "1000, 1"})
    public void perimeter_matchesArcLength(final double a, final double b) {
        final int pieces = 200_000;
        double sum = 0;
        for (int i = 0; i < pieces; i++) {
            final double t = (i + 0.5) * 2 * Math.PI / pieces;
            sum += Math.hypot(a * Math.sin(t), b * Math.cos(t));
        }
        final double arcLength = sum * 2 * Math.PI / pieces;
        assertEquals(arcLength, new Ellipse(CENTER, a, b).perimeter(), 1e-9 * arcLength);
    }

    // A very flat ellipse has a perimeter close to four times its major semi-axis.
    @Test
    public void perimeter_flat() {
        assertEquals(4, new Ellipse(CENTER, 1, 1e-9).perimeter(), 1e-8);
        assertEquals(4, new Ellipse(CENTER, 1, Double.MIN_VALUE).perimeter(), 1e-13);
    }

    // Huge and tiny semi-axes give a finite perimeter in proportion, with no overflow or underflow.
    @Test
    public void perimeter_extremeScales() {
        final double unit = new Ellipse(CENTER, 1, 0.3).perimeter();

        assertEquals(unit * 1e300, new Ellipse(CENTER, 1e300, 3e299).perimeter(), unit * 1e288);
        assertEquals(unit * 1e-300, new Ellipse(CENTER, 1e-300, 3e-301).perimeter(), unit * 1e-312);
    }

    // The perimeter is the same however the ellipse is turned or moved.
    @Test
    public void perimeter_ignoresRotationAndCenter() {
        assertEquals(new Ellipse(Point2D.ORIGIN, 3, 2).perimeter(),
                new Ellipse(new Point2D(5, 5), 3, 2, 1).perimeter());
    }

    // Eccentricity is √(1 - (b/a)^2): 0 for a circle, 0.8 for semi-axes 5 and 3.
    @Test
    public void eccentricity() {
        assertEquals(0, new Ellipse(CENTER, 2, 2).eccentricity());
        assertEquals(0.8, new Ellipse(CENTER, 5, 3).eccentricity(), 1e-15);
        assertEquals(0.8, new Ellipse(CENTER, 3, 5).eccentricity(), 1e-15);
    }

    // The focal distance is √(major^2 - minor^2).
    @Test
    public void focalDistance() {
        assertEquals(4, new Ellipse(CENTER, 5, 3).focalDistance(), 1e-14);
        assertEquals(0, new Ellipse(CENTER, 5, 5).focalDistance());
    }

    // The foci lie on the major axis: along x when a > b, along y when b > a.
    @Test
    public void foci_axisAligned() {
        assertPoints(List.of(new Point2D(-3, -2), new Point2D(5, -2)), new Ellipse(CENTER, 5, 3).foci());
        assertPoints(List.of(new Point2D(1, -6), new Point2D(1, 2)), new Ellipse(CENTER, 3, 5).foci());
    }

    // The foci of a turned ellipse turn with it.
    @Test
    public void foci_turned() {
        final Ellipse ellipse = new Ellipse(Point2D.ORIGIN, 5, 3, Math.PI / 2);

        assertPoints(List.of(new Point2D(0, -4), new Point2D(0, 4)), ellipse.foci());
    }

    // A circle's two foci are both its center.
    @Test
    public void foci_circle() {
        assertEquals(List.of(CENTER, CENTER), new Ellipse(CENTER, 2, 2).foci());
    }

    // Every point of the ellipse is the major axis's length away from the two foci added together.
    @Test
    public void foci_sumOfDistances() {
        final Ellipse ellipse = new Ellipse(new Point2D(0.5, 3), 4, 7, 0.9);
        final List<Point2D> foci = ellipse.foci();

        for (int i = 0; i < 360; i += 15) {
            final Point2D point = ellipse.pointAt(Math.toRadians(i));
            assertEquals(14, point.distanceTo(foci.get(0)) + point.distanceTo(foci.get(1)), 1e-12);
        }
    }

    // The vertices end the major axis and the co-vertices end the minor axis.
    @Test
    public void verticesAndCoVertices() {
        assertPoints(List.of(new Point2D(-4, -2), new Point2D(6, -2)), new Ellipse(CENTER, 5, 3).vertices());
        assertPoints(List.of(new Point2D(1, -5), new Point2D(1, 1)), new Ellipse(CENTER, 5, 3).coVertices());
        assertPoints(List.of(new Point2D(1, -7), new Point2D(1, 3)), new Ellipse(CENTER, 3, 5).vertices());
        assertPoints(List.of(new Point2D(4, -2), new Point2D(-2, -2)), new Ellipse(CENTER, 3, 5).coVertices());
    }

    // The point at t is (h + a·cos t, k + b·sin t) for an ellipse that is not turned.
    @Test
    public void pointAt_notTurned() {
        final Ellipse ellipse = new Ellipse(CENTER, 3, 2);

        assertPoint(4, -2, ellipse.pointAt(0));
        assertPoint(1, 0, ellipse.pointAt(Math.PI / 2));
        assertPoint(-2, -2, ellipse.pointAt(Math.PI));
        assertPoint(1, -4, ellipse.pointAt(3 * Math.PI / 2));
    }

    // The points of a turned ellipse are turned about its center.
    @Test
    public void pointAt_turned() {
        final Ellipse ellipse = new Ellipse(CENTER, 3, 2, Math.PI / 2);

        assertPoint(1, 1, ellipse.pointAt(0));
        assertPoint(-1, -2, ellipse.pointAt(Math.PI / 2));
    }

    // NaN and infinite parameters are rejected.
    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void pointAt_nonFinite_rejected(final double t) {
        assertThrows(IllegalArgumentException.class, () -> new Ellipse(CENTER, 3, 2).pointAt(t));
    }

    // Every point the ellipse gives is on it, turned or not, despite rounding.
    @ParameterizedTest
    @ValueSource(doubles = {0, 0.3, 1, 2.5})
    public void pointAt_isOnEllipse(final double rotation) {
        final Ellipse ellipse = new Ellipse(new Point2D(0.1, 0.2), 0.7, 0.3, rotation);

        for (int i = 0; i < 360; i++) {
            final Point2D point = ellipse.pointAt(Math.toRadians(i));
            assertTrue(ellipse.isOnEllipse(point), "angle " + i);
            assertTrue(ellipse.contains(point), "angle " + i);
        }
    }

    // Inside points are contained but not on the ellipse; outside points are neither.
    @Test
    public void containsAndIsOn() {
        final Ellipse ellipse = new Ellipse(CENTER, 3, 2);

        assertTrue(ellipse.contains(CENTER));
        assertFalse(ellipse.isOnEllipse(CENTER));
        assertTrue(ellipse.contains(new Point2D(3.9, -2)));
        assertFalse(ellipse.contains(new Point2D(4.01, -2)));
        assertFalse(ellipse.isOnEllipse(new Point2D(4.01, -2)));
        // Inside the bounding box but outside the ellipse.
        assertFalse(ellipse.contains(new Point2D(3.9, -0.1)));
    }

    // Containment follows the ellipse when it is turned.
    @Test
    public void contains_turned() {
        final Ellipse ellipse = new Ellipse(Point2D.ORIGIN, 3, 1, Math.PI / 2);

        assertTrue(ellipse.contains(new Point2D(0, 2.9)));
        assertFalse(ellipse.contains(new Point2D(2.9, 0)));
    }

    // Containment checks reject a null point.
    @Test
    public void nullPoint_rejected() {
        final Ellipse ellipse = new Ellipse(CENTER, 3, 2);

        assertThrows(NullPointerException.class, () -> ellipse.contains(null));
        assertThrows(NullPointerException.class, () -> ellipse.isOnEllipse(null));
    }

    // Ellipses are equal when center, semi-axes in order and angle are; equal ellipses hash alike.
    @Test
    public void equalsAndHashCode() {
        final Ellipse ellipse = new Ellipse(CENTER, 3, 2, 0.5);
        final Ellipse same = new Ellipse(CENTER, 3, 2, 0.5);

        assertEquals(ellipse, same);
        assertEquals(ellipse.hashCode(), same.hashCode());
        assertEquals(ellipse, ellipse);
        assertNotEquals(ellipse, new Ellipse(Point2D.ORIGIN, 3, 2, 0.5));
        assertNotEquals(ellipse, new Ellipse(CENTER, 4, 2, 0.5));
        assertNotEquals(ellipse, new Ellipse(CENTER, 3, 1, 0.5));
        assertNotEquals(ellipse, new Ellipse(CENTER, 3, 2, 0.6));
        assertNotEquals(ellipse, new Ellipse(CENTER, 2, 3, 0.5 + Math.PI / 2));
        assertNotEquals(ellipse, null);
        assertNotEquals(ellipse, new Circle(CENTER, 3));
    }

    // An ellipse that is not turned prints its standard-form equation.
    @Test
    public void toString_equation() {
        assertEquals("(x - 1)^2/9 + (y + 2)^2/4 = 1", new Ellipse(CENTER, 3, 2).toString());
        assertEquals("x^2/0.25 + y^2/16 = 1", new Ellipse(Point2D.ORIGIN, 0.5, 4).toString());
        assertEquals("x^2/2 + (y - 3)^2/1 = 1", new Ellipse(new Point2D(0, 3), Math.sqrt(2), 1).toString());
        assertEquals("x^2/3.141592653589793^2 + (y - 3)^2/1 = 1",
                new Ellipse(new Point2D(0, 3), Math.PI, 1).toString());
    }

    // A turned ellipse is described in words.
    @Test
    public void toString_turned() {
        assertEquals("ellipse with center (1, -2), semi-axes a = 3 and b = 2, turned by 0.5 radians",
                new Ellipse(CENTER, 3, 2, 0.5).toString());
    }

    // A circle as an ellipse has the circle's center and both semi-axes equal to its radius.
    @Test
    public void circleAsEllipse() {
        final Circle circle = new Circle(CENTER, 2);
        final Ellipse ellipse = circle.asEllipse();

        assertEquals(new Ellipse(CENTER, 2, 2), ellipse);
        assertTrue(ellipse.isCircle());
        assertEquals(circle.area(), ellipse.area());
        assertEquals(circle.perimeter(), ellipse.perimeter(), 1e-15);
        assertEquals("(x - 1)^2/4 + (y + 2)^2/4 = 1", ellipse.toString());
    }

    private static void assertPoint(final double x, final double y, final Point2D actual) {
        assertEquals(x, actual.x(), 1e-12);
        assertEquals(y, actual.y(), 1e-12);
    }

    private static void assertPoints(final List<Point2D> expected, final List<Point2D> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertPoint(expected.get(i).x(), expected.get(i).y(), actual.get(i));
        }
    }
}
