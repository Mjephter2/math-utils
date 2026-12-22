package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Line;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LineTests {

    // The coefficients are kept as given, and -0.0 is stored as 0.0.
    @Test
    public void coefficients() {
        final Line line = new Line(-0.0, 2, -0.0);
        assertEquals(0.0, line.a());
        assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(line.a()));
        assertEquals(2, line.b());
        assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(line.c()));
    }

    // Coefficients must be finite, and a and b cannot both be 0.
    @ParameterizedTest
    @CsvSource({"NaN, 1, 1", "1, Infinity, 1", "1, 1, -Infinity", "0, 0, 1", "0, 0, 0"})
    public void invalid(final double a, final double b, final double c) {
        assertThrows(IllegalArgumentException.class, () -> new Line(a, b, c));
    }

    // The line through two points holds both of them.
    @Test
    public void through() {
        final Line line = Line.through(new Point2D(1, 2), new Point2D(3, 6));
        assertEquals(new Line(4, -2, 0), line);
        assertTrue(line.contains(new Point2D(1, 2)));
        assertTrue(line.contains(new Point2D(3, 6)));
        assertTrue(line.contains(new Point2D(-1, -2)));
        assertFalse(line.contains(new Point2D(1, 3)));
        assertEquals(new Line(0, -2, -10), Line.through(new Point2D(1, 5), new Point2D(3, 5)));
    }

    // Two equal points do not make a line.
    @Test
    public void throughOnePoint() {
        assertThrows(IllegalArgumentException.class, () -> Line.through(new Point2D(1, 2), new Point2D(1, 2)));
        assertThrows(NullPointerException.class, () -> Line.through(null, new Point2D(1, 2)));
    }

    // y = mx + k is written as -mx + y = k.
    @Test
    public void ofSlope() {
        assertEquals(new Line(-2, 1, 3), Line.ofSlope(2, 3));
        assertTrue(Line.ofSlope(2, 3).contains(new Point2D(1, 5)));
    }

    // Containment allows for rounding, relative to the size of the numbers.
    @Test
    public void containsWithRounding() {
        final Line line = Line.ofSlope(0.1, 0.2);
        assertTrue(line.contains(new Point2D(1, 0.1 + 0.2)));
        assertTrue(new Line(1, 1, 1e12).contains(new Point2D(1e12, 1e-3)));
        assertFalse(new Line(1, 1, 1e12).contains(new Point2D(1e12, 1e4)));
    }

    // The equation leaves out terms with a coefficient of 0 and does not write a coefficient of 1.
    @Test
    public void text() {
        assertEquals("2x - y = 3", new Line(2, -1, 3).toString());
        assertEquals("-x + 2.5y = -1", new Line(-1, 2.5, -1).toString());
        assertEquals("y = 3", new Line(0, 1, 3).toString());
        assertEquals("-y = 0", new Line(0, -1, 0).toString());
        assertEquals("x = -2", new Line(1, 0, -2).toString());
        assertEquals("(1/3)x + y = 1", new Line(1.0 / 3, 1, 1).toString());
        assertEquals("x + (1/3)y = 1", new Line(1, 1.0 / 3, 1).toString());
    }
}
