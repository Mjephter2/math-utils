package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Parabola;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ParabolaTests {

    private static final Point2D VERTEX = new Point2D(1, -2);

    // The vertex, focal length and direction are kept as given.
    @Test
    public void accessors() {
        final Parabola parabola = new Parabola(VERTEX, 2, 0.5);

        assertEquals(VERTEX, parabola.vertex());
        assertEquals(2, parabola.focalLength());
        assertEquals(0.5, parabola.direction());
    }

    // Zero, negative, NaN and infinite focal lengths are rejected.
    @ParameterizedTest
    @ValueSource(doubles = {0, -0.0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidFocalLength_rejected(final double focalLength) {
        assertThrows(IllegalArgumentException.class, () -> new Parabola(VERTEX, focalLength, 0));
    }

    // A zero, NaN or infinite p is rejected by the vertical and horizontal factories.
    @ParameterizedTest
    @ValueSource(doubles = {0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidP_rejected(final double p) {
        assertThrows(IllegalArgumentException.class, () -> Parabola.vertical(VERTEX, p));
        assertThrows(IllegalArgumentException.class, () -> Parabola.horizontal(VERTEX, p));
    }

    // NaN and infinite directions are rejected.
    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    public void invalidDirection_rejected(final double direction) {
        assertThrows(IllegalArgumentException.class, () -> new Parabola(VERTEX, 1, direction));
    }

    // A null vertex is rejected.
    @Test
    public void nullVertex_rejected() {
        assertThrows(NullPointerException.class, () -> new Parabola(null, 1, 0));
        assertThrows(NullPointerException.class, () -> Parabola.vertical(null, 1));
    }

    // The direction is kept in [0, 2π): turning by 2π more or less gives the same parabola.
    @Test
    public void direction_normalized() {
        assertEquals(0.5, new Parabola(VERTEX, 1, 0.5 + 2 * Math.PI).direction(), 1e-15);
        assertEquals(2 * Math.PI - 0.5, new Parabola(VERTEX, 1, -0.5).direction(), 1e-15);
        assertEquals(0, new Parabola(VERTEX, 1, 2 * Math.PI).direction());
        assertEquals(Math.PI, new Parabola(VERTEX, 1, -Math.PI).direction(), 1e-15);
        assertEquals(0, new Parabola(VERTEX, 1, -1e-20).direction());
        assertEquals(new Parabola(VERTEX, 1, 0), new Parabola(VERTEX, 1, -0.0));
    }

    // vertical opens up for positive p and down for negative p; horizontal opens right and left.
    @Test
    public void factories_directions() {
        assertEquals(Math.PI / 2, Parabola.vertical(VERTEX, 2).direction());
        assertEquals(3 * Math.PI / 2, Parabola.vertical(VERTEX, -2).direction());
        assertEquals(0, Parabola.horizontal(VERTEX, 2).direction());
        assertEquals(Math.PI, Parabola.horizontal(VERTEX, -2).direction());
        assertEquals(2, Parabola.vertical(VERTEX, -2).focalLength());
        assertEquals(2, Parabola.horizontal(VERTEX, -2).focalLength());
    }

    // The focus and directrix point are the focal length from the vertex, on either side along the axis.
    @Test
    public void focusAndDirectrix() {
        assertPoint(1, 0, Parabola.vertical(VERTEX, 2).focus());
        assertPoint(1, -4, Parabola.vertical(VERTEX, 2).directrixPoint());
        assertPoint(1, -4, Parabola.vertical(VERTEX, -2).focus());
        assertPoint(3, -2, Parabola.horizontal(VERTEX, 2).focus());
        assertPoint(-1, -2, Parabola.horizontal(VERTEX, 2).directrixPoint());
        assertPoint(-1, -2, Parabola.horizontal(VERTEX, -2).focus());
    }

    // The latus rectum is 4p.
    @Test
    public void latusRectum() {
        assertEquals(12, Parabola.vertical(VERTEX, -3).latusRectum());
    }

    // The points of an upward parabola are (h + t, k + t^2/(4p)).
    @Test
    public void pointAt_upward() {
        final Parabola parabola = Parabola.vertical(VERTEX, 0.25);

        assertPoint(1, -2, parabola.pointAt(0));
        assertPoint(3, 2, parabola.pointAt(2));
        assertPoint(-2, 7, parabola.pointAt(-3));
    }

    // The points of a parabola that opens right are (h + t^2/(4p), k - t).
    @Test
    public void pointAt_right() {
        final Parabola parabola = Parabola.horizontal(Point2D.ORIGIN, 1);

        assertPoint(1, -2, parabola.pointAt(2));
        assertPoint(1, 2, parabola.pointAt(-2));
    }

    // NaN and infinite parameters are rejected, as is a point too far away to be finite.
    @Test
    public void pointAt_invalid_rejected() {
        final Parabola parabola = Parabola.vertical(VERTEX, 1);

        assertThrows(IllegalArgumentException.class, () -> parabola.pointAt(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> parabola.pointAt(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> parabola.pointAt(1e300));
    }

    // Every point the parabola gives is on it, in any direction, despite rounding.
    @ParameterizedTest
    @ValueSource(doubles = {0, 0.3, Math.PI / 2, 2.5, Math.PI, 4, 3 * Math.PI / 2, 6})
    public void pointAt_isOnParabola(final double direction) {
        final Parabola parabola = new Parabola(new Point2D(0.1, 0.2), 0.7, direction);

        for (int i = -100; i <= 100; i++) {
            final Point2D point = parabola.pointAt(i * 0.37);
            assertTrue(parabola.isOnParabola(point), "t = " + i * 0.37);
            assertTrue(parabola.contains(point), "t = " + i * 0.37);
        }
    }

    // Points far along a parabola still count as on it, as the tolerance grows with distance.
    @Test
    public void isOnParabola_farAway() {
        final Parabola parabola = Parabola.vertical(VERTEX, 0.01);

        assertTrue(parabola.isOnParabola(parabola.pointAt(1e5)));
    }

    // The focus is inside, the directrix side is outside, and off-curve points are not on it.
    @Test
    public void containsAndIsOn() {
        final Parabola parabola = Parabola.vertical(Point2D.ORIGIN, 1);

        assertTrue(parabola.contains(new Point2D(0, 1)));
        assertFalse(parabola.isOnParabola(new Point2D(0, 1)));
        assertTrue(parabola.contains(new Point2D(1.9, 1)));
        assertFalse(parabola.contains(new Point2D(2.1, 1)));
        assertFalse(parabola.contains(new Point2D(0, -0.5)));
        assertTrue(parabola.isOnParabola(new Point2D(2, 1)));
        assertFalse(parabola.isOnParabola(new Point2D(2.001, 1)));
    }

    // Containment checks reject a null point.
    @Test
    public void nullPoint_rejected() {
        final Parabola parabola = Parabola.vertical(VERTEX, 1);

        assertThrows(NullPointerException.class, () -> parabola.contains(null));
        assertThrows(NullPointerException.class, () -> parabola.isOnParabola(null));
    }

    // Parabolas are equal when vertex, focal length and direction are; equal parabolas hash alike.
    @Test
    public void equalsAndHashCode() {
        final Parabola parabola = Parabola.vertical(VERTEX, 2);
        final Parabola same = new Parabola(VERTEX, 2, Math.PI / 2);

        assertEquals(parabola, same);
        assertEquals(parabola.hashCode(), same.hashCode());
        assertEquals(parabola, parabola);
        assertNotEquals(parabola, Parabola.vertical(Point2D.ORIGIN, 2));
        assertNotEquals(parabola, Parabola.vertical(VERTEX, 3));
        assertNotEquals(parabola, Parabola.vertical(VERTEX, -2));
        assertNotEquals(parabola, null);
        assertNotEquals(parabola, "(x - 1)^2 = 8(y + 2)");
    }

    // Parabolas opening up, down, right and left print their standard equations.
    @Test
    public void toString_standardForms() {
        assertEquals("(x - 1)^2 = 8(y + 2)", Parabola.vertical(VERTEX, 2).toString());
        assertEquals("(x - 1)^2 = -8(y + 2)", Parabola.vertical(VERTEX, -2).toString());
        assertEquals("(y + 2)^2 = 8(x - 1)", Parabola.horizontal(VERTEX, 2).toString());
        assertEquals("(y + 2)^2 = -8(x - 1)", Parabola.horizontal(VERTEX, -2).toString());
    }

    // At the origin the brackets go, and a coefficient of 1 or -1 is left out.
    @Test
    public void toString_simplified() {
        assertEquals("x^2 = 8y", Parabola.vertical(Point2D.ORIGIN, 2).toString());
        assertEquals("x^2 = y", Parabola.vertical(Point2D.ORIGIN, 0.25).toString());
        assertEquals("y^2 = -x", Parabola.horizontal(Point2D.ORIGIN, -0.25).toString());
        assertEquals("x^2 = y + 2", Parabola.vertical(new Point2D(0, -2), 0.25).toString());
        assertEquals("(x - 1)^2 = -(y - 3)", Parabola.vertical(new Point2D(1, 3), -0.25).toString());
        assertEquals("y^2 = 2.5x", Parabola.horizontal(Point2D.ORIGIN, 0.625).toString());
    }

    // A fractional coefficient is put in brackets so it is not read as dividing by the variable.
    @Test
    public void toString_fractionCoefficient() {
        assertEquals("x^2 = (4/3)y", Parabola.vertical(Point2D.ORIGIN, 1.0 / 3).toString());
        assertEquals("x^2 = (-4/3)(y - 1)", Parabola.vertical(new Point2D(0, 1), -1.0 / 3).toString());
    }

    // A parabola that opens in any other direction is described in words.
    @Test
    public void toString_turned() {
        assertEquals("parabola with vertex (1, -2), focal length 3, opening toward 0.5 radians",
                new Parabola(VERTEX, 3, 0.5).toString());
    }

    private static void assertPoint(final double x, final double y, final Point2D actual) {
        assertEquals(x, actual.x(), 1e-12);
        assertEquals(y, actual.y(), 1e-12);
    }
}
