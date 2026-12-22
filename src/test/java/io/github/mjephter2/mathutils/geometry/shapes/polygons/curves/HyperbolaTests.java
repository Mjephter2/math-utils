package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Hyperbola;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class HyperbolaTests {

    private static final Point2D CENTER = new Point2D(1, -2);

    // The center, semi-axes and angle are kept as given.
    @Test
    public void accessors() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 3, 4, 0.5);

        assertEquals(CENTER, hyperbola.center());
        assertEquals(3, hyperbola.a());
        assertEquals(4, hyperbola.b());
        assertEquals(0.5, hyperbola.rotation());
    }

    // The three-argument constructor makes a hyperbola that is not turned; vertical turns it by π/2.
    @Test
    public void constructors() {
        assertEquals(new Hyperbola(CENTER, 3, 4, 0), new Hyperbola(CENTER, 3, 4));
        assertEquals(Math.PI / 2, Hyperbola.vertical(CENTER, 3, 4).rotation());
    }

    // Zero, negative, NaN and infinite semi-axes are rejected, in either place.
    @ParameterizedTest
    @ValueSource(doubles = {0, -0.0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidSemiAxis_rejected(final double length) {
        assertThrows(IllegalArgumentException.class, () -> new Hyperbola(CENTER, length, 1));
        assertThrows(IllegalArgumentException.class, () -> new Hyperbola(CENTER, 1, length));
        assertThrows(IllegalArgumentException.class, () -> Hyperbola.vertical(CENTER, length, 1));
    }

    // NaN and infinite angles are rejected.
    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidRotation_rejected(final double rotation) {
        assertThrows(IllegalArgumentException.class, () -> new Hyperbola(CENTER, 3, 4, rotation));
    }

    // A null center is rejected.
    @Test
    public void nullCenter_rejected() {
        assertThrows(NullPointerException.class, () -> new Hyperbola(null, 3, 4));
        assertThrows(NullPointerException.class, () -> Hyperbola.vertical(null, 3, 4));
    }

    // The angle is kept in [0, π): turning by π more or less gives the same hyperbola.
    @Test
    public void rotation_normalized() {
        assertEquals(0.5, new Hyperbola(CENTER, 3, 4, 0.5 + Math.PI).rotation(), 1e-15);
        assertEquals(Math.PI - 0.5, new Hyperbola(CENTER, 3, 4, -0.5).rotation(), 1e-15);
        assertEquals(0, new Hyperbola(CENTER, 3, 4, Math.PI).rotation());
        assertEquals(0, new Hyperbola(CENTER, 3, 4, -1e-20).rotation());
        assertEquals(new Hyperbola(CENTER, 3, 4, 0), new Hyperbola(CENTER, 3, 4, -0.0));
        assertEquals(Hyperbola.vertical(CENTER, 3, 4), new Hyperbola(CENTER, 3, 4, -Math.PI / 2));
    }

    // The focal distance is √(a^2 + b^2) and the eccentricity √(1 + (b/a)^2).
    @Test
    public void focalDistanceAndEccentricity() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 3, 4);

        assertEquals(5, hyperbola.focalDistance());
        assertEquals(5.0 / 3, hyperbola.eccentricity(), 1e-15);
        assertEquals(Math.sqrt(2), new Hyperbola(CENTER, 7, 7).eccentricity(), 1e-15);
    }

    // Huge semi-axes give a finite focal distance, with no overflow.
    @Test
    public void focalDistance_huge() {
        assertEquals(5e300, new Hyperbola(CENTER, 3e300, 4e300).focalDistance(), 1e288);
    }

    // Foci and vertices lie on the transverse axis: along x, or along y for a vertical hyperbola.
    @Test
    public void fociAndVertices() {
        assertPoints(List.of(new Point2D(-4, -2), new Point2D(6, -2)), new Hyperbola(CENTER, 3, 4).foci());
        assertPoints(List.of(new Point2D(-2, -2), new Point2D(4, -2)), new Hyperbola(CENTER, 3, 4).vertices());
        assertPoints(List.of(new Point2D(1, -7), new Point2D(1, 3)), Hyperbola.vertical(CENTER, 3, 4).foci());
        assertPoints(List.of(new Point2D(1, -5), new Point2D(1, 1)), Hyperbola.vertical(CENTER, 3, 4).vertices());
    }

    // The asymptotes have slopes ±b/a, turned with the hyperbola.
    @Test
    public void asymptoteAngles() {
        final double spread = Math.atan(4.0 / 3);

        assertAngles(List.of(Math.PI - spread, spread), new Hyperbola(CENTER, 3, 4).asymptoteAngles());
        assertAngles(List.of(Math.PI / 2 - spread, Math.PI / 2 + spread),
                Hyperbola.vertical(CENTER, 3, 4).asymptoteAngles());
        assertAngles(List.of(3 * Math.PI / 4, Math.PI / 4), new Hyperbola(CENTER, 1, 1).asymptoteAngles());
    }

    // The points are (h ± a·cosh t, k + b·sinh t), one on each branch.
    @Test
    public void pointAt_notTurned() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 3, 4);

        assertPoint(4, -2, hyperbola.pointAt(0));
        assertPoint(-2, -2, hyperbola.otherBranchPointAt(0));
        assertPoint(1 + 3 * Math.cosh(1), -2 + 4 * Math.sinh(1), hyperbola.pointAt(1));
        assertPoint(1 - 3 * Math.cosh(1), -2 - 4 * Math.sinh(1), hyperbola.otherBranchPointAt(-1));
    }

    // The branches of a vertical hyperbola open up and down.
    @Test
    public void pointAt_vertical() {
        final Hyperbola hyperbola = Hyperbola.vertical(CENTER, 3, 4);

        assertPoint(1, 1, hyperbola.pointAt(0));
        assertPoint(1, -5, hyperbola.otherBranchPointAt(0));
    }

    // NaN and infinite parameters are rejected, as is a point too far away to be finite.
    @Test
    public void pointAt_invalid_rejected() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 3, 4);

        assertThrows(IllegalArgumentException.class, () -> hyperbola.pointAt(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> hyperbola.otherBranchPointAt(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> hyperbola.pointAt(1000));
    }

    // Every point the hyperbola gives, on both branches, is on it, turned or not, despite rounding.
    @ParameterizedTest
    @ValueSource(doubles = {0, 0.3, Math.PI / 2, 2.5})
    public void pointAt_isOnHyperbola(final double rotation) {
        final Hyperbola hyperbola = new Hyperbola(new Point2D(0.1, 0.2), 0.7, 0.3, rotation);

        for (int i = -50; i <= 50; i++) {
            final double t = i * 0.1;
            assertTrue(hyperbola.isOnHyperbola(hyperbola.pointAt(t)), "t = " + t);
            assertTrue(hyperbola.isOnHyperbola(hyperbola.otherBranchPointAt(t)), "other t = " + t);
            assertTrue(hyperbola.contains(hyperbola.pointAt(t)), "t = " + t);
        }
    }

    // Points far along a branch still count as on it, as the tolerance grows with distance.
    @Test
    public void isOnHyperbola_farAway() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 0.5, 2);

        assertTrue(hyperbola.isOnHyperbola(hyperbola.pointAt(15)));
    }

    // Points at a focus are inside a branch, the center is between the branches, and off-curve points are not on it.
    @Test
    public void containsAndIsOn() {
        final Hyperbola hyperbola = new Hyperbola(Point2D.ORIGIN, 3, 4);

        assertTrue(hyperbola.contains(new Point2D(5, 0)));
        assertTrue(hyperbola.contains(new Point2D(-5, 0)));
        assertFalse(hyperbola.isOnHyperbola(new Point2D(5, 0)));
        assertFalse(hyperbola.contains(Point2D.ORIGIN));
        assertFalse(hyperbola.contains(new Point2D(2.9, 0)));
        assertTrue(hyperbola.isOnHyperbola(new Point2D(3, 0)));
        assertTrue(hyperbola.isOnHyperbola(new Point2D(-3, 0)));
        assertFalse(hyperbola.isOnHyperbola(new Point2D(3.001, 0)));
        assertFalse(hyperbola.contains(new Point2D(0, 10)));
    }

    // Containment checks reject a null point.
    @Test
    public void nullPoint_rejected() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 3, 4);

        assertThrows(NullPointerException.class, () -> hyperbola.contains(null));
        assertThrows(NullPointerException.class, () -> hyperbola.isOnHyperbola(null));
    }

    // Hyperbolas are equal when center, semi-axes and angle are; equal hyperbolas hash alike.
    @Test
    public void equalsAndHashCode() {
        final Hyperbola hyperbola = new Hyperbola(CENTER, 3, 4, 0.5);
        final Hyperbola same = new Hyperbola(CENTER, 3, 4, 0.5);

        assertEquals(hyperbola, same);
        assertEquals(hyperbola.hashCode(), same.hashCode());
        assertEquals(hyperbola, hyperbola);
        assertNotEquals(hyperbola, new Hyperbola(Point2D.ORIGIN, 3, 4, 0.5));
        assertNotEquals(hyperbola, new Hyperbola(CENTER, 2, 4, 0.5));
        assertNotEquals(hyperbola, new Hyperbola(CENTER, 3, 5, 0.5));
        assertNotEquals(hyperbola, new Hyperbola(CENTER, 3, 4, 0.6));
        assertNotEquals(hyperbola, null);
        assertNotEquals(hyperbola, "hyperbola");
    }

    // Hyperbolas opening left and right, or up and down, print their standard equations.
    @Test
    public void toString_standardForms() {
        assertEquals("(x - 1)^2/9 - (y + 2)^2/16 = 1", new Hyperbola(CENTER, 3, 4).toString());
        assertEquals("(y + 2)^2/9 - (x - 1)^2/16 = 1", Hyperbola.vertical(CENTER, 3, 4).toString());
        assertEquals("x^2/1 - y^2/0.25 = 1", new Hyperbola(Point2D.ORIGIN, 1, 0.5).toString());
        assertEquals("x^2/2 - y^2/1 = 1", new Hyperbola(Point2D.ORIGIN, Math.sqrt(2), 1).toString());
        assertEquals("x^2/3.141592653589793^2 - y^2/1 = 1", new Hyperbola(Point2D.ORIGIN, Math.PI, 1).toString());
    }

    // A hyperbola turned by any other angle is described in words.
    @Test
    public void toString_turned() {
        assertEquals("hyperbola with center (1, -2), semi-axes a = 3 and b = 4, turned by 0.5 radians",
                new Hyperbola(CENTER, 3, 4, 0.5).toString());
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

    private static void assertAngles(final List<Double> expected, final List<Double> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i), actual.get(i), 1e-15);
        }
    }
}
