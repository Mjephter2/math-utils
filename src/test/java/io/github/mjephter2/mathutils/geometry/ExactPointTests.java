package io.github.mjephter2.mathutils.geometry;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ExactPointTests {

    private static final ExactNumber ROOT_TWO = ExactNumber.of(2).sqrt().orElseThrow();

    // Null coordinates are refused.
    @Test
    public void nullCoordinates() {
        assertThrows(NullPointerException.class, () -> new ExactPoint(null, ExactNumber.ONE));
        assertThrows(NullPointerException.class, () -> new ExactPoint(ExactNumber.ONE, null));
    }

    // A point's decimals are read as the fractions they are written as.
    @Test
    public void ofPoint() {
        assertEquals(new ExactPoint(ExactNumber.fraction(1, 10), ExactNumber.of(-3)),
                ExactPoint.of(new Point2D(0.1, -3)));
    }

    // Rounding gives the nearest doubles.
    @Test
    public void toPoint2D() {
        assertEquals(new Point2D(Math.sqrt(2), 0.5),
                new ExactPoint(ROOT_TWO, ExactNumber.fraction(1, 2)).toPoint2D());
    }

    // The text and LaTeX forms write each coordinate exactly.
    @Test
    public void text() {
        final ExactPoint point = new ExactPoint(ExactNumber.ONE.add(ROOT_TWO), ExactNumber.fraction(-1, 3));
        assertEquals("(1 + \u221a2, -1/3)", point.toString());
        assertEquals("\\left(1 + \\sqrt{2}, -\\frac{1}{3}\\right)", point.toLatex());
    }

    // Points are equal when their coordinates are.
    @Test
    public void equality() {
        assertEquals(new ExactPoint(ExactNumber.ONE, ROOT_TWO), new ExactPoint(ExactNumber.ONE, ROOT_TWO));
        assertEquals(new ExactPoint(ExactNumber.ONE, ROOT_TWO).hashCode(),
                new ExactPoint(ExactNumber.ONE, ROOT_TWO).hashCode());
        assertNotEquals(new ExactPoint(ExactNumber.ONE, ROOT_TWO), new ExactPoint(ROOT_TWO, ExactNumber.ONE));
    }
}
